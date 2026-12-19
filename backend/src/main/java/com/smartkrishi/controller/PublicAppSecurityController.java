package com.smartkrishi.controller;

import com.smartkrishi.service.AppSecuritySettings;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
public class PublicAppSecurityController {
    private final AppSecuritySettings settings;

    public PublicAppSecurityController(AppSecuritySettings settings) {
        this.settings = settings;
    }

    @GetMapping("/app-security")
    public Map<String, Object> appSecurity() {
        return settings.publicAppSecurity();
    }
}
