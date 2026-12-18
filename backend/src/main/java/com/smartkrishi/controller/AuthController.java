package com.smartkrishi.controller;

import com.smartkrishi.entity.ActivityLog;
import com.smartkrishi.entity.User;
import com.smartkrishi.repository.ActivityLogRepository;
import com.smartkrishi.repository.UserRepository;
import com.smartkrishi.service.AuthTokenService;
import com.smartkrishi.service.PasswordLoginService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final ActivityLogRepository activityLogRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final AuthTokenService authTokenService;
    private final PasswordLoginService passwordLoginService;

    public AuthController(UserRepository userRepository,
                          ActivityLogRepository activityLogRepository,
                          BCryptPasswordEncoder passwordEncoder,
                          AuthTokenService authTokenService,
                          PasswordLoginService passwordLoginService) {
        this.userRepository = userRepository;
        this.activityLogRepository = activityLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.authTokenService = authTokenService;
        this.passwordLoginService = passwordLoginService;
    }

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody Map<String, String> req) {
        String fullName = req.getOrDefault("fullName", "").trim();
        String email = req.getOrDefault("email", "").trim().toLowerCase();
        String phone = normalizePhone(req.getOrDefault("phone", ""));
        String password = req.getOrDefault("password", "");

        if (fullName.isEmpty() || email.isEmpty() || phone.isEmpty() || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("Enter your name, a valid email address, and a valid international phone number.");
        }
        if (password.length() < 12) throw new IllegalArgumentException("Password must be at least 12 characters.");
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }
        if (userRepository.existsByPhone(phone)) {
            throw new IllegalArgumentException("An account with this mobile number already exists.");
        }

        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole("FARMER");
        user.setVillage(req.getOrDefault("village", ""));
        user.setDistrict(req.getOrDefault("district", ""));
        user.setState(req.getOrDefault("state", ""));
        user.setActive(true);
        user.setDeleted(false);
        user.setKycStatus("PENDING");

        User saved = userRepository.save(user);
        activityLogRepository.save(new ActivityLog(saved.getFullName(), "FARMER", "REGISTER",
                "New farmer registered from " + saved.getDistrict() + ", " + saved.getState()));

        return Map.of("message", "Account created. You can now sign in with your email and password.", "userId", saved.getId());
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> req) {
        return passwordLoginService.login(req);
    }

    @PostMapping("/logout")
    public Map<String, String> logout(@RequestHeader(value = "X-Auth-Token", required = false) String token) {
        authTokenService.invalidateToken(token);
        return Map.of("message", "Logged out successfully");
    }

    @GetMapping("/me")
    public User me(@RequestHeader("X-Auth-Token") String token) {
        return authTokenService.requireUser(token);
    }

    private String normalizePhone(String value) {
        String normalized = value == null ? "" : value.trim().replaceAll("[\\s()\\-]", "");
        if (normalized.matches("\\d{10}")) normalized = "+91" + normalized;
        if (!normalized.matches("\\+[1-9]\\d{7,14}")) return "";
        return normalized;
    }
}
