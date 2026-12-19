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
        return settings.findBySettingKey(APP_PIN_KEY)
                .map(SystemSetting::getSettingValue)
                .map(Boolean::parseBoolean)
                .orElse(true);
    }

    @Transactional
    public boolean setAppPinEnabled(boolean enabled) {
        SystemSetting setting = settings.findBySettingKey(APP_PIN_KEY)
                .orElseGet(() -> new SystemSetting(APP_PIN_KEY, Boolean.toString(enabled)));
        setting.setSettingValue(Boolean.toString(enabled));
        setting.setUpdatedAt(LocalDateTime.now());
        settings.save(setting);
        return enabled;
    }

    public Map<String, Object> publicAppSecurity() {
        return Map.of("pinLoginEnabled", isAppPinEnabled(), "allowedPinLengths", new int[]{4, 6});
    }
}
