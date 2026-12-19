package com.smartkrishi.service;

import com.smartkrishi.entity.SystemSetting;
import com.smartkrishi.repository.SystemSettingRepository;
import java.time.LocalDateTime;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppSecuritySettings {
    private static final String APP_PIN_KEY = "MOBILE_APP_PIN_ENABLED";
    private final SystemSettingRepository settings;

    public AppSecuritySettings(SystemSettingRepository settings) {
        this.settings = settings;
    }

    public boolean isAppPinEnabled() {
        // Mobile PIN authentication is retired. Ignore any older persisted setting.
        return false;
    }

    @Transactional
    public boolean setAppPinEnabled(boolean enabled) {
        if (enabled) {
            throw new IllegalArgumentException("Mobile app PIN sign-in has been removed. Use email and password.");
        }
        SystemSetting setting = settings.findBySettingKey(APP_PIN_KEY)
                .orElseGet(() -> new SystemSetting(APP_PIN_KEY, "false"));
        setting.setSettingValue("false");
        setting.setUpdatedAt(LocalDateTime.now());
        settings.save(setting);
        return false;
    }

    public Map<String, Object> publicAppSecurity() {
        return Map.of("pinLoginEnabled", false);
    }
}
