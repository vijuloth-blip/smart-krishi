package com.smartkrishi.controller;

import com.smartkrishi.entity.ActivityLog;
import com.smartkrishi.entity.User;
import com.smartkrishi.repository.ActivityLogRepository;
import com.smartkrishi.service.AppSecuritySettings;
import com.smartkrishi.service.AuthTokenService;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/security")
public class AdminSecurityController {
    private final AppSecuritySettings settings;
    private final AuthTokenService tokens;
    private final ActivityLogRepository activities;

    public AdminSecurityController(AppSecuritySettings settings, AuthTokenService tokens,
                                   ActivityLogRepository activities) {
        this.settings = settings;
        this.tokens = tokens;
        this.activities = activities;
    }

    @GetMapping("/app-pin")
    public Map<String, Object> getAppPinSettings(@RequestHeader("X-Auth-Token") String token) {
        tokens.requireSuperAdmin(token);
        return Map.of("pinLoginEnabled", settings.isAppPinEnabled(), "allowedPinLengths", new int[]{4, 6});
    }

    @PatchMapping("/app-pin")
    public Map<String, Object> updateAppPinSettings(@RequestHeader("X-Auth-Token") String token,
                                                    @RequestBody Map<String, Object> body) {
        User admin = tokens.requireSuperAdmin(token);
        Object rawEnabled = body.get("pinLoginEnabled");
        if (!(rawEnabled instanceof Boolean enabled)) {
            throw new IllegalArgumentException("Choose whether app PIN sign-in is enabled or disabled.");
        }
        settings.setAppPinEnabled(enabled);
        activities.save(new ActivityLog(admin.getFullName(), admin.getRole(), "APP_PIN_POLICY",
                "Turned mobile app PIN sign-in " + (enabled ? "on" : "off")));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("pinLoginEnabled", enabled);
        result.put("allowedPinLengths", new int[]{4, 6});
        result.put("message", enabled ? "App PIN sign-in enabled." : "App PIN sign-in disabled.");
        return result;
    }
}
