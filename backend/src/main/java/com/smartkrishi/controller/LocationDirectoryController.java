package com.smartkrishi.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.text.Normalizer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Public location lookups backed by India's Local Government Directory.
 * Karnataka hobli names come from the Karnataka SUJALA location service.
 */
@RestController
@RequestMapping("/api/public/locations")
public class LocationDirectoryController {
    private static final String LGD_API = "https://api.dharun.dev/v1/lgd";
    private static final String KARNATAKA_API = "https://mobservice.sujala3lri.karnataka.gov.in/api";
    private final RestClient client;

    public LocationDirectoryController() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(4));
        requestFactory.setReadTimeout(Duration.ofSeconds(8));
        this.client = RestClient.builder().requestFactory(requestFactory).build();
    }

    @GetMapping("/states")
    public Map<String, Object> states() {
        return lgd("/states", Map.of());
    }

    @GetMapping("/districts")
    public Map<String, Object> districts(@RequestParam long state) {
        return lgd("/districts", Map.of("state", String.valueOf(state)));
    }

    @GetMapping("/subdistricts")
    public Map<String, Object> subdistricts(@RequestParam long district) {
        return lgd("/subdistricts", Map.of("district", String.valueOf(district)));
    }

    @GetMapping("/villages")
    public Map<String, Object> villages(@RequestParam long subdistrict) {
        return lgd("/villages", Map.of("subdistrict", String.valueOf(subdistrict)));
    }

    @GetMapping("/karnataka/districts")
    @SuppressWarnings("unchecked")
    public Map<String, Object> karnatakaDistricts() {
        List<Map<String, Object>> raw = karnatakaList("/GetDistrict", Map.of("culture", "0"));
        List<Map<String, Object>> districts = raw.stream().map(row -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("code", string(row.get("District_Code")));
            item.put("name", string(row.get("District_Name")));
            return item;
        }).toList();
        return directoryResult(districts, "Karnataka SUJALA / Government of Karnataka");
    }

    @GetMapping("/karnataka/taluks")
    public Map<String, Object> karnatakaTaluks(@RequestParam String district) {
        List<Map<String, Object>> raw = karnatakaList("/GetTaluk", Map.of("district", safeName(district), "culture", "0"));
        List<Map<String, Object>> rows = nestedList(raw, "talukList");
        List<Map<String, Object>> taluks = rows.stream().map(row -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("code", string(row.get("Taluk_Code")));
            item.put("name", string(row.get("Taluk_Name")));
            return item;
        }).toList();
        return directoryResult(taluks, "Karnataka SUJALA / Government of Karnataka");
    }

    @GetMapping("/karnataka/hoblis")
    public Map<String, Object> karnatakaHoblis(@RequestParam String district, @RequestParam String taluk) {
        Map<String, String> talukMatch = resolveKarnatakaTaluk(district, taluk);
        List<Map<String, Object>> raw = karnatakaList("/GetHobli", Map.of(
                "TalukID", talukMatch.get("code"), "District", talukMatch.get("district"), "culture", "0"));
        List<Map<String, Object>> hoblis = raw.stream().map(row -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("code", string(row.get("KGISHobliID")));
            item.put("name", string(row.get("KGISHobliName")));
            return item;
        }).toList();
        return directoryResult(hoblis, "Karnataka SUJALA / Government of Karnataka");
    }

    @GetMapping("/karnataka/villages")
    public Map<String, Object> karnatakaVillages(@RequestParam String district,
                                                  @RequestParam String taluk,
                                                  @RequestParam String hobli) {
        Map<String, String> talukMatch = resolveKarnatakaTaluk(district, taluk);
        List<Map<String, Object>> raw = karnatakaList("/GetVillage", Map.of(
                "hobliID", safeName(hobli), "talukID", talukMatch.get("code"), "culture", "0"));
        Map<String, String> pincodes = karnatakaVillagePincodes(district, taluk);
        List<Map<String, Object>> villages = raw.stream().map(row -> {
            String name = string(row.get("Village_Name"));
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("code", string(row.get("Village_Code")));
            item.put("name", name);
            item.put("pincode", pincodes.getOrDefault(normalize(name), ""));
            return item;
        }).toList();
        return directoryResult(villages, "Karnataka SUJALA / Government of Karnataka; PIN lookup from LGD");
    }

    private Map<String, Object> lgd(String path, Map<String, String> params) {
        try {
            URI uri = query(LGD_API + path, params);
            Map<String, Object> result = client.get().uri(uri).retrieve().body(Map.class);
            if (result == null || !(result.get("data") instanceof List<?>)) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "The location directory returned an invalid response.");
            }
            return result;
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "The government location directory is temporarily unavailable.");
        }
    }

    private List<Map<String, Object>> karnatakaList(String path, Map<String, String> params) {
        try {
            Object body = client.get().uri(query(KARNATAKA_API + path, params)).retrieve().body(Object.class);
            if (body instanceof List<?> list) {
                return list.stream().filter(Map.class::isInstance).map(value -> (Map<String, Object>) value).toList();
            }
            if (body instanceof Map<?, ?> map) {
                Map<String, Object> wrapper = new LinkedHashMap<>();
                map.forEach((key, value) -> wrapper.put(String.valueOf(key), value));
                return List.of(wrapper);
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "The Karnataka location directory returned an invalid response.");
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "The Karnataka location directory is temporarily unavailable.");
        }
    }

    private Map<String, String> resolveKarnatakaTaluk(String district, String requestedTaluk) {
        String safeDistrict = safeName(district);
        List<Map<String, Object>> response = karnatakaList("/GetTaluk", Map.of("district", safeDistrict, "culture", "0"));
        List<Map<String, Object>> taluks = nestedList(response, "talukList");
        Map<String, Object> match = uniqueNameMatch(taluks, requestedTaluk, "Taluk_Name");
        if (match == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a valid Karnataka taluk.");
        }
        Map<String, String> resolved = new HashMap<>();
        resolved.put("district", safeDistrict);
        resolved.put("code", string(match.get("Taluk_Code")));
        return resolved;
    }

    private Map<String, String> karnatakaVillagePincodes(String districtName, String talukName) {
        Map<String, Object> stateData = lgd("/states", Map.of());
        Map<String, Object> state = findByName(dataList(stateData), "Karnataka");
        if (state == null) return Map.of();
        Map<String, Object> districtData = lgd("/districts", Map.of("state", string(state.get("code"))));
        Map<String, Object> district = findByName(dataList(districtData), districtName);
        if (district == null) return Map.of();
        Map<String, Object> subdistrictData = lgd("/subdistricts", Map.of("district", string(district.get("code"))));
        Map<String, Object> subdistrict = findByName(dataList(subdistrictData), talukName);
        if (subdistrict == null) return Map.of();
        Map<String, Object> villageData = lgd("/villages", Map.of("subdistrict", string(subdistrict.get("code"))));
        Map<String, String> index = new HashMap<>();
        for (Map<String, Object> village : dataList(villageData)) {
            String pincode = string(village.get("pincode"));
            if (!pincode.isBlank()) index.put(normalize(string(village.get("name"))), pincode);
        }
        return index;
    }

    private Map<String, Object> findByName(List<Map<String, Object>> rows, String name) {
        return uniqueNameMatch(rows, name, "name");
    }

    private Map<String, Object> uniqueNameMatch(List<Map<String, Object>> rows, String name, String key) {
        String wanted = normalize(name);
        List<Map<String, Object>> exact = rows.stream().filter(row -> normalize(string(row.get(key))).equals(wanted)).toList();
        if (exact.size() == 1) return exact.getFirst();
        if (!exact.isEmpty()) return null;
        String consonants = consonantKey(name);
        if (consonants.length() < 4) return null;
        List<Map<String, Object>> close = rows.stream().filter(row -> consonantKey(string(row.get(key))).equals(consonants)).toList();
        return close.size() == 1 ? close.getFirst() : null;
    }

    private List<Map<String, Object>> nestedList(List<Map<String, Object>> wrapperRows, String key) {
        if (wrapperRows.isEmpty() || !(wrapperRows.getFirst().get(key) instanceof List<?> list)) return List.of();
        return list.stream().filter(Map.class::isInstance).map(value -> (Map<String, Object>) value).toList();
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> dataList(Map<String, Object> payload) {
        Object data = payload.get("data");
        return data instanceof List<?> list ? list.stream().filter(Map.class::isInstance)
                .map(value -> (Map<String, Object>) value).toList() : List.of();
    }

    private Map<String, Object> directoryResult(List<Map<String, Object>> data, String source) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("data", data);
        result.put("count", data.size());
        result.put("source", source);
        return result;
    }

    private URI query(String base, Map<String, String> params) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(base);
        params.forEach(builder::queryParam);
        return builder.build().encode().toUri();
    }

    private String safeName(String value) {
        String cleaned = value == null ? "" : value.trim();
        if (cleaned.isBlank() || cleaned.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid location name is required.");
        }
        return cleaned;
    }

    private String string(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private String normalize(String value) {
        return Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    private String consonantKey(String value) {
        return normalize(value).replaceAll("[aeiou]", "");
    }
}
