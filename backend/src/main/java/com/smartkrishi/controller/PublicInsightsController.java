package com.smartkrishi.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/public")
public class PublicInsightsController {
    private static final String MARKET_RESOURCE = "https://api.data.gov.in/resource/9ef84268-d588-465a-a308-a864a43d0070";
    private static final String MARKET_API_DETAILS = "https://data.gov.in/apis/9ef84268-d588-465a-a308-a864a43d0070";
    private static final int MARKET_PAGE_SIZE = 100;
    private static final int ALL_MARKET_ROWS_CAP = 1000;
    private final RestClient restClient = RestClient.create();
    private final String dataGovApiKey;

    public PublicInsightsController(@Value("${DATA_GOV_IN_API_KEY:}") String dataGovApiKey) {
        this.dataGovApiKey = dataGovApiKey == null ? "" : dataGovApiKey.trim();
    }

    @GetMapping("/market-prices")
    @SuppressWarnings("unchecked")
    public Map<String, Object> marketPrices(@RequestParam(required = false) String state,
                                             @RequestParam(required = false) String district,
                                             @RequestParam(required = false) String commodity,
                                             @RequestParam(defaultValue = "false") boolean all) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("source", "AGMARKNET / Open Government Data India");
        result.put("sourceUrl", "https://data.gov.in/catalog/current-daily-price-various-commodities-various-markets-mandi");
        result.put("apiUrl", MARKET_API_DETAILS);
        result.put("records", List.of());
        result.put("priceUnit", "INR/quintal");
        result.put("dataFrequency", "Daily");
        result.put("retrievedAt", OffsetDateTime.now(ZoneId.of("Asia/Kolkata")).toString());
        result.put("configured", !dataGovApiKey.isBlank());
        result.put("available", false);
        if (dataGovApiKey.isBlank()) {
            result.put("message", "Official mandi feed is not configured. Add DATA_GOV_IN_API_KEY after enabling this dataset API on data.gov.in.");
            return result;
        }

        try {
            List<Map<String, Object>> records = new ArrayList<>();
            long reportedTotal = 0;
            int rawRowsRead = 0;
            int rowCap = all ? ALL_MARKET_ROWS_CAP : MARKET_PAGE_SIZE;
            boolean providerError = false;
            Map<String, Object> providerErrorPayload = Map.of();
            while (rawRowsRead < rowCap) {
                int pageLimit = Math.min(MARKET_PAGE_SIZE, rowCap - rawRowsRead);
                UriComponentsBuilder uri = UriComponentsBuilder.fromHttpUrl(MARKET_RESOURCE)
                        .queryParam("api-key", dataGovApiKey)
                        .queryParam("format", "json")
                        .queryParam("offset", rawRowsRead)
                        .queryParam("limit", pageLimit)
                        .queryParam("sort[arrival_date]", "desc");
                addFilter(uri, "state.keyword", state);
                addFilter(uri, "district", district);
                addFilter(uri, "commodity", commodity);
                Map<String, Object> payload = restClient.get().uri(uri.build().encode().toUri())
                        .retrieve().body(Map.class);
                if (payload == null) {
                    result.put("message", records.isEmpty()
                            ? "The market-data provider returned an empty response."
                            : "The provider returned partial results. Try again to load the remaining observations.");
                    break;
                }
                providerError = isProviderError(payload);
                providerErrorPayload = payload;
                if (payload.get("total") != null) reportedTotal = parseLong(payload.get("total"), reportedTotal);
                Object rawRecords = payload.get("records");
                int pageRows = 0;
                if (rawRecords instanceof List<?> rawList) {
                    pageRows = rawList.size();
                    for (Object raw : rawList) {
                        if (raw instanceof Map<?, ?> row) records.add(normalizeMarketRecord(row));
                    }
                }
                rawRowsRead += pageRows;
                if (!all || pageRows < pageLimit || (reportedTotal > 0 && rawRowsRead >= reportedTotal)) break;
            }
            records.removeIf(row -> row.get("min_price") == null && row.get("modal_price") == null && row.get("max_price") == null);
            result.put("records", records);
            result.put("total", reportedTotal > 0 ? reportedTotal : rawRowsRead);
            result.put("count", records.size());
            result.put("truncated", all && reportedTotal > rawRowsRead);
            result.put("available", !records.isEmpty());
            result.put("apiAccessEnabled", true);
            if (records.isEmpty() && providerError) {
                result.put("apiAccessEnabled", false);
                result.put("message", providerErrorMessage(providerErrorPayload));
            } else if (records.isEmpty()) {
                result.put("message", "No market rows were returned for these filters. Check the spelling or try a wider location.");
            } else if (Boolean.TRUE.equals(result.get("truncated"))) {
                result.put("message", "Latest available daily mandi observations. Showing up to 1,000 rows; narrow the search to view a smaller district or commodity result.");
            } else {
                result.put("message", "Latest available daily mandi observations. Prices update as markets report; this is not a live streaming quote.");
            }
            return result;
        } catch (RestClientResponseException exception) {
            int status = exception.getStatusCode().value();
            result.put("apiAccessEnabled", false);
            result.put("message", status == 404
                    ? "The AGMARKNET API is not enabled for this dataset yet. Request access on the data.gov.in API details page, then keep DATA_GOV_IN_API_KEY configured in Render."
                    : status == 401 || status == 403
                    ? "The data.gov.in API key is invalid or does not have access to this dataset."
                    : status == 429
                    ? "The government data service is temporarily rate limited. Try again shortly."
                    : "The government market-price service is temporarily unavailable. Try again later.");
            return result;
        } catch (Exception exception) {
            result.put("apiAccessEnabled", false);
            result.put("message", "The official market feed could not be reached. Try again later or open the AGMARKNET source.");
            return result;
        }
    }

    private Map<String, Object> normalizeMarketRecord(Map<?, ?> raw) {
        Map<String, Object> row = new LinkedHashMap<>();
        raw.forEach((key, value) -> row.put(String.valueOf(key), value));
        putCanonical(row, "state", raw, "state", "statename");
        putCanonical(row, "district", raw, "district", "districtname");
        putCanonical(row, "market", raw, "market", "marketname");
        putCanonical(row, "commodity", raw, "commodity", "commodityname");
        putCanonical(row, "variety", raw, "variety", "varietyname");
        putCanonical(row, "arrival_date", raw, "arrivaldate", "date");
        putCanonical(row, "min_price", raw, "minprice", "minimumprice", "minpricersquintal", "minimumpriceinrsperquintal");
        putCanonical(row, "modal_price", raw, "modalprice", "modelprice", "modalpricersquintal", "modalpriceinrsperquintal");
        putCanonical(row, "max_price", raw, "maxprice", "maximumprice", "maxpricersquintal", "maximumpriceinrsperquintal");
        row.put("price_unit", "INR/quintal");
        row.put("min_price_per_kg", perKilogram(row.get("min_price")));
        row.put("modal_price_per_kg", perKilogram(row.get("modal_price")));
        row.put("max_price_per_kg", perKilogram(row.get("max_price")));
        return row;
    }

    private void putCanonical(Map<String, Object> target, String field, Map<?, ?> raw, String... aliases) {
        Object value = null;
        for (Map.Entry<?, ?> entry : raw.entrySet()) {
            String key = String.valueOf(entry.getKey()).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
            for (String alias : aliases) {
                if (key.equals(alias)) {
                    value = entry.getValue();
                    break;
                }
            }
            if (value != null) break;
        }
        target.put(field, value);
    }

    private BigDecimal perKilogram(Object pricePerQuintal) {
        if (pricePerQuintal == null || String.valueOf(pricePerQuintal).isBlank()) return null;
        try {
            return new BigDecimal(String.valueOf(pricePerQuintal).replace(",", "").trim())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private long parseLong(Object value, long fallback) {
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    @GetMapping("/crop-guide")
    public Map<String, Object> cropGuide(@RequestParam(required = false) String state,
                                         @RequestParam(required = false) String soil) {
        int month = LocalDate.now(ZoneId.of("Asia/Kolkata")).getMonthValue();
        String season = month >= 6 && month <= 9 ? "Kharif"
                : (month >= 10 || month <= 2) ? "Rabi" : "Zaid";
        String region = state == null || state.isBlank() ? "India" : state.trim();
        String soilType = soil == null || soil.isBlank() ? "Any soil" : soil.trim();
        List<Map<String, String>> ideas = ideasFor(region, season, soilType);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("state", region);
        result.put("soil", soilType);
        result.put("season", season);
        result.put("ideas", ideas);
        result.put("basis", "Indicative Indian seasonal and soil-suitability guide; not a field-specific IMD forecast.");
        result.put("advisoryUrl", "https://mausam.imd.gov.in/responsive/agromet_adv_ser_state_current.php");
        return result;
    }

    private void addFilter(UriComponentsBuilder uri, String field, String value) {
        if (value != null && !value.isBlank()) {
            uri.queryParam("filters[" + field + "]", value.trim());
        }
    }

    private boolean isProviderError(Map<String, Object> payload) {
        Object status = payload.get("status");
        Object error = payload.get("error");
        String message = String.valueOf(payload.getOrDefault("message", "")).toLowerCase(Locale.ROOT);
        return "error".equalsIgnoreCase(String.valueOf(status))
                || Boolean.TRUE.equals(error)
                || "true".equalsIgnoreCase(String.valueOf(error))
                || message.contains("not exist") || message.contains("not enabled")
                || message.contains("not found") || message.contains("request api")
                || message.contains("unauthorized") || message.contains("access denied")
                || message.contains("forbidden") || message.contains("invalid api key");
    }

    private String providerErrorMessage(Map<String, Object> payload) {
        String providerMessage = String.valueOf(payload.getOrDefault("message", "")).toLowerCase(Locale.ROOT);
        if (providerMessage.contains("not exist") || providerMessage.contains("not enabled")
                || providerMessage.contains("not found") || providerMessage.contains("request api")) {
            return "The data.gov.in API is not enabled for this AGMARKNET dataset. Open its API details page and request access; then keep DATA_GOV_IN_API_KEY configured in Render.";
        }
        if (providerMessage.contains("api key") || providerMessage.contains("unauthorized")
                || providerMessage.contains("access denied") || providerMessage.contains("forbidden")) {
            return "data.gov.in rejected the API key or the key does not have access to this dataset. Check the key and dataset access in Render and data.gov.in.";
        }
        return "data.gov.in returned an API error. Check that the AGMARKNET API is enabled for this dataset and that the Render API key has access.";
    }

    private List<Map<String, String>> ideasFor(String state, String season, String soil) {
        String s = state.toLowerCase(Locale.ROOT);
        String soilKey = soil.toLowerCase(Locale.ROOT);
        List<Map<String, String>> ideas = new ArrayList<>();
        if (s.contains("karnataka")) {
            if (season.equals("Kharif")) {
                add(ideas, "Ragi (finger millet)", "Red or shallow soils", "Rainfed option for lower and irregular rainfall; avoid waterlogging.");
                add(ideas, "Maize", "Well-drained loam", "Use where monsoon onset and drainage are suitable.");
                add(ideas, "Tur (pigeon pea)", "Well-drained black or loamy soil", "Long-duration pulse; plan sowing around reliable monsoon onset.");
                add(ideas, "Groundnut", "Red sandy loam", "Needs a well-drained seedbed and suitable rainfall at flowering.");
            } else if (season.equals("Rabi")) {
                add(ideas, "Chickpea", "Black or well-drained loamy soil", "Rabi pulse option where stored soil moisture is adequate.");
                add(ideas, "Sorghum (jowar)", "Black soil", "Dryland cereal option; select locally recommended variety.");
                add(ideas, "Safflower", "Black soil", "Oilseed option for areas with limited post-monsoon water.");
            } else {
                add(ideas, "Green gram", "Well-drained loamy soil", "Short-duration pulse; plan irrigation and heat protection.");
                add(ideas, "Groundnut", "Red sandy loam", "Summer option only where irrigation is assured.");
                add(ideas, "Vegetables", "Well-drained fertile soil", "Choose a short-duration crop suited to local water availability.");
            }
        } else if (s.contains("maharashtra")) {
            if (season.equals("Kharif")) {
                add(ideas, "Soybean", "Medium to deep black soil", "Requires a well-drained field; avoid waterlogging.");
                add(ideas, "Tur (pigeon pea)", "Black or well-drained loamy soil", "Long-duration crop; check rainfall outlook before sowing.");
                add(ideas, "Cotton", "Deep black soil", "Long season and higher input commitment; check local advisories.");
                add(ideas, "Pearl millet", "Light or sandy soil", "Drought-tolerant cereal option for suitable districts.");
            } else if (season.equals("Rabi")) {
                add(ideas, "Chickpea", "Black or loamy soil", "Useful pulse option where residual moisture is sufficient.");
                add(ideas, "Sorghum (jowar)", "Black soil", "Rabi dryland cereal; choose a locally approved variety.");
                add(ideas, "Wheat", "Loamy soil with irrigation", "Consider only with reliable irrigation and a suitable sowing window.");
            } else {
                add(ideas, "Green gram", "Well-drained loamy soil", "Short duration; ensure irrigation is available.");
                add(ideas, "Summer vegetables", "Fertile, well-drained soil", "Select local varieties and budget for irrigation.");
            }
        } else {
            if (season.equals("Kharif")) {
                add(ideas, "Millets", "Light or rainfed soils", "Compare locally adapted finger millet, sorghum, or pearl millet varieties.");
                add(ideas, "Maize", "Well-drained loamy soil", "Suitable only when rainfall onset and drainage match local advice.");
                add(ideas, "Pulses", "Well-drained soil", "Consider pigeon pea or green gram where local calendars recommend them.");
                add(ideas, "Groundnut", "Red sandy loam", "Requires good drainage and an appropriate rainfall window.");
            } else if (season.equals("Rabi")) {
                add(ideas, "Chickpea", "Loamy or black soil", "Rabi pulse; align sowing to local temperature and moisture.");
                add(ideas, "Mustard", "Well-drained loamy soil", "Oilseed option in suitable northern and central districts.");
                add(ideas, "Wheat", "Fertile soil with assured irrigation", "Use district-level sowing dates and avoid heat-sensitive late sowing.");
            } else {
                add(ideas, "Green gram", "Well-drained loamy soil", "Short-duration pulse option where irrigation is available.");
                add(ideas, "Groundnut", "Red sandy loam", "Summer crop only with reliable water and local seed guidance.");
                add(ideas, "Vegetables", "Fertile, well-drained soil", "Choose short-duration crops suited to local temperatures.");
            }
        }
        if (soilKey.contains("black")) {
            ideas.sort((a, b) -> Boolean.compare(!a.get("soilFit").toLowerCase(Locale.ROOT).contains("black"), !b.get("soilFit").toLowerCase(Locale.ROOT).contains("black")));
        } else if (soilKey.contains("red") || soilKey.contains("sandy")) {
            ideas.sort((a, b) -> Boolean.compare(!a.get("soilFit").toLowerCase(Locale.ROOT).contains("red") && !a.get("soilFit").toLowerCase(Locale.ROOT).contains("light"), !b.get("soilFit").toLowerCase(Locale.ROOT).contains("red") && !b.get("soilFit").toLowerCase(Locale.ROOT).contains("light")));
        }
        return ideas;
    }

    private void add(List<Map<String, String>> ideas, String crop, String soilFit, String note) {
        Map<String, String> idea = new LinkedHashMap<>();
        idea.put("crop", crop);
        idea.put("soilFit", soilFit);
        idea.put("note", note);
        ideas.add(idea);
    }
}
