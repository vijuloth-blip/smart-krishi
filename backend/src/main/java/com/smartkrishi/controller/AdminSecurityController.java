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
        return Map.of("pinLoginEnabled", false);
    }

    @PatchMapping("/app-pin")
    public Map<String, Object> updateAppPinSettings(@RequestHeader("X-Auth-Token") String token,
                                                    @RequestBody Map<String, Object> body) {
        User admin = tokens.requireSuperAdmin(token);
        Object rawEnabled = body.get("pinLoginEnabled");
        if (!(rawEnabled instanceof Boolean enabled)) {
            throw new IllegalArgumentException("Choose whether app PIN sign-in is enabled or disabled.");
        }
        boolean pinLoginEnabled = settings.setAppPinEnabled(enabled);
        activities.save(new ActivityLog(admin.getFullName(), admin.getRole(), "APP_PIN_POLICY",
                "Confirmed mobile app PIN sign-in is disabled"));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("pinLoginEnabled", pinLoginEnabled);
        result.put("message", "App PIN sign-in is disabled. Use email and password.");
        return result;
    }
}
