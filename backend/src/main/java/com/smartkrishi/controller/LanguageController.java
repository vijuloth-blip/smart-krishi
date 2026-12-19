package com.smartkrishi.controller;

import com.smartkrishi.service.BhashiniTranslationService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/language")
public class LanguageController {
    private static final int MAX_REQUESTS_PER_MINUTE = 60;
    private final BhashiniTranslationService translations;
    private final ConcurrentHashMap<String, RequestWindow> requestWindows = new ConcurrentHashMap<>();

    public LanguageController(BhashiniTranslationService translations) { this.translations = translations; }

    @GetMapping
    public Map<String, Object> languages() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("provider", "BHASHINI");
        result.put("configured", translations.isConfigured());
        result.put("languages", BhashiniTranslationService.LANGUAGES.entrySet().stream()
                .map(entry -> Map.of("code", entry.getKey(), "name", entry.getValue()))
                .toList());
        return result;
    }

    @PostMapping("/translate")
    public Map<String, Object> translate(@RequestBody Map<String, Object> request, HttpServletRequest servletRequest) {
        enforceRateLimit(clientKey(servletRequest));
        Object rawTarget = request.get("targetLanguage");
        String target = rawTarget == null ? "" : String.valueOf(rawTarget).trim().toLowerCase(java.util.Locale.ROOT);
        if (!BhashiniTranslationService.LANGUAGES.containsKey(target)) throw new IllegalArgumentException("Choose one of the supported Indian languages.");
        Object rawTexts = request.get("texts");
        if (!(rawTexts instanceof List<?> list) || list.isEmpty() || list.size() > 20) {
            throw new IllegalArgumentException("Translate between 1 and 20 text strings at a time.");
        }
        List<String> texts = new ArrayList<>();
        int totalCharacters = 0;
        for (Object text : list) {
            if (!(text instanceof String string)) throw new IllegalArgumentException("Translation input must be plain text.");
            if (string.isBlank() || string.length() > 900) throw new IllegalArgumentException("Each translation text must contain 1 to 900 characters.");
            totalCharacters += string.length();
            if (totalCharacters > 4500) throw new IllegalArgumentException("Translate no more than 4,500 characters at a time.");
            texts.add(string);
        }
        return Map.of("targetLanguage", target, "translations", translations.translateEnglish(texts, target));
    }

    private void enforceRateLimit(String key) {
        long now = System.currentTimeMillis();
        requestWindows.entrySet().removeIf(entry -> entry.getValue().startedAt < now - 60_000L);
        RequestWindow window = requestWindows.computeIfAbsent(key, ignored -> new RequestWindow(now));
        synchronized (window) {
            if (now - window.startedAt >= 60_000L) { window.startedAt = now; window.count = 0; }
            if (++window.count > MAX_REQUESTS_PER_MINUTE) throw new IllegalStateException("Too many translation requests. Wait one minute and try again.");
        }
    }

    private String clientKey(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) return forwarded.split(",", 2)[0].trim();
        return request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
    }

    private static final class RequestWindow {
        private long startedAt;
        private int count;
        private RequestWindow(long startedAt) { this.startedAt = startedAt; }
    }
}
