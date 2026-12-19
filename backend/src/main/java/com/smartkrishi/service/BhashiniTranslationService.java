package com.smartkrishi.service;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.boot.web.client.RestTemplateBuilder;

@Service
public class BhashiniTranslationService {
    private static final String ENDPOINT = "https://dhruva-api.bhashini.gov.in/services/inference/pipeline";
    private final String apiKey;
    private final String serviceId;
    private final RestTemplate http;

    public BhashiniTranslationService(RestTemplateBuilder builder,
                                      @Value("${BHASHINI_INFERENCE_API_KEY:}") String apiKey,
                                      @Value("${BHASHINI_TRANSLATION_SERVICE_ID:ai4bharat/indictrans-v2-all-gpu--t4}") String serviceId) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.serviceId = serviceId == null || serviceId.isBlank() ? "ai4bharat/indictrans-v2-all-gpu--t4" : serviceId.trim();
        this.http = builder.setConnectTimeout(Duration.ofSeconds(5)).setReadTimeout(Duration.ofSeconds(25)).build();
    }

    public boolean isConfigured() { return !apiKey.isBlank(); }

    public List<String> translateEnglish(List<String> sourceTexts, String targetLanguage) {
        if (!isConfigured()) throw new IllegalStateException("Language translation is not configured. Add BHASHINI_INFERENCE_API_KEY to the server environment.");
        if (sourceTexts == null || sourceTexts.isEmpty() || sourceTexts.size() > 20) throw new IllegalArgumentException("Translate between 1 and 20 text strings at a time.");
        String target = targetLanguage == null ? "" : targetLanguage.trim().toLowerCase(java.util.Locale.ROOT);
        if (!LANGUAGES.containsKey(target)) throw new IllegalArgumentException("Choose one of the supported Indian languages.");
        if ("en".equals(target)) return List.copyOf(sourceTexts);

        int totalCharacters = 0;
        List<Map<String, String>> inputs = new ArrayList<>();
        for (String text : sourceTexts) {
            String safeText = text == null ? "" : text.trim();
            if (safeText.length() > 900) throw new IllegalArgumentException("A UI text string is too long to translate.");
            totalCharacters += safeText.length();
            inputs.add(Map.of("source", safeText));
        }
        if (totalCharacters > 4500) throw new IllegalArgumentException("Translate no more than 4,500 characters at a time.");

        Map<String, Object> language = Map.of("sourceLanguage", "en", "targetLanguage", target);
        Map<String, Object> config = Map.of("language", language, "serviceId", serviceId);
        Map<String, Object> task = Map.of("taskType", "translation", "config", config);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("pipelineTasks", List.of(task));
        body.put("inputData", Map.of("input", inputs));
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        headers.set("Authorization", apiKey);

        final JsonNode response;
        try {
            response = http.postForObject(ENDPOINT, new HttpEntity<>(body, headers), JsonNode.class);
        } catch (RestClientException ex) {
            throw new IllegalStateException("The language translation provider is unavailable. Please try again.");
        }
        JsonNode outputs = response == null ? null : response.path("pipelineResponse").path(0).path("output");
        if (outputs == null || !outputs.isArray() || outputs.size() != sourceTexts.size()) {
            throw new IllegalStateException("The language provider returned an incomplete translation. Please try again.");
        }
        List<String> translated = new ArrayList<>();
        outputs.forEach(item -> translated.add(item.path("target").asText("")));
        if (translated.stream().anyMatch(String::isBlank)) throw new IllegalStateException("The language provider returned an empty translation. Please try again.");
        return translated;
    }

    public static final Map<String, String> LANGUAGES = Map.ofEntries(
            Map.entry("as", "Assamese"), Map.entry("bn", "Bengali"), Map.entry("brx", "Bodo"),
            Map.entry("doi", "Dogri"), Map.entry("gu", "Gujarati"), Map.entry("hi", "Hindi"),
            Map.entry("kn", "Kannada"), Map.entry("ks", "Kashmiri"), Map.entry("kok", "Konkani"),
            Map.entry("mai", "Maithili"), Map.entry("ml", "Malayalam"), Map.entry("mni", "Manipuri"),
            Map.entry("mr", "Marathi"), Map.entry("ne", "Nepali"), Map.entry("or", "Odia"),
            Map.entry("pa", "Punjabi"), Map.entry("sa", "Sanskrit"), Map.entry("sat", "Santali"),
            Map.entry("sd", "Sindhi"), Map.entry("ta", "Tamil"), Map.entry("te", "Telugu"),
            Map.entry("ur", "Urdu"), Map.entry("en", "English"));
}
