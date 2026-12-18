package com.smartkrishi.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/public")
public class PublicInsightsController {
    private static final String MARKET_RESOURCE = "https://api.data.gov.in/resource/9ef84268-d588-465a-a308-a864a43d0070";
    private final RestClient restClient = RestClient.create();
    private final String dataGovApiKey;

    public PublicInsightsController(@Value("${DATA_GOV_IN_API_KEY:}") String dataGovApiKey) {
        this.dataGovApiKey = dataGovApiKey == null ? "" : dataGovApiKey.trim();
    }

    @GetMapping("/market-prices")
    @SuppressWarnings("unchecked")
    public Map<String, Object> marketPrices(@RequestParam(required = false) String state,
                                             @RequestParam(required = false) String district,
                                             @RequestParam(required = false) String commodity) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("source", "AGMARKNET / Open Government Data India");
        result.put("sourceUrl", "https://data.gov.in/catalog/current-daily-price-various-commodities-various-markets-mandi");
        result.put("records", List.of());
        result.put("configured", !dataGovApiKey.isBlank());
        result.put("available", false);
        if (dataGovApiKey.isBlank()) {
            result.put("message", "Official mandi feed is not configured. Add DATA_GOV_IN_API_KEY after enabling this dataset API on data.gov.in.");
            return result;
        }

        try {
            UriComponentsBuilder uri = UriComponentsBuilder.fromHttpUrl(MARKET_RESOURCE)
                    .queryParam("api-key", dataGovApiKey)
                    .queryParam("format", "json")
                    .queryParam("limit", 100);
            addFilter(uri, "state", state);
            addFilter(uri, "district", district);
            addFilter(uri, "commodity", commodity);
            Map<String, Object> payload = restClient.get().uri(uri.build().encode().toUri())
                    .retrieve().body(Map.class);
            if (payload == null) {
                result.put("message", "The market-data provider returned an empty response.");
                return result;
            }
            Object rawRecords = payload.get("records");
            List<Map<String, Object>> records = rawRecords instanceof List<?> ? (List<Map<String, Object>>) rawRecords : List.of();
            result.put("records", records);
            result.put("count", records.size());
            result.put("available", !records.isEmpty());
            result.put("message", records.isEmpty()
                    ? "No market rows were returned for these filters. Check the spelling or try a wider location."
                    : "Daily mandi observations from the official dataset. Rates are not streaming prices.");
            return result;
        } catch (Exception exception) {
            result.put("message", "The official market feed could not be reached. Try again later or open the AGMARKNET source.");
            return result;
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
