package com.smartkrishi.controller;

import com.smartkrishi.entity.ActivityLog;
import com.smartkrishi.entity.User;
import com.smartkrishi.repository.ActivityLogRepository;
import com.smartkrishi.repository.UserRepository;
import com.smartkrishi.service.AuthTokenService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final ActivityLogRepository activityLogRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final AuthTokenService authTokenService;
    private final com.smartkrishi.service.OtpLoginService otpLoginService;

    public AuthController(UserRepository userRepository,
                          ActivityLogRepository activityLogRepository,
                          BCryptPasswordEncoder passwordEncoder,
                          AuthTokenService authTokenService,
                          com.smartkrishi.service.OtpLoginService otpLoginService) {
        this.userRepository = userRepository;
        this.activityLogRepository = activityLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.authTokenService = authTokenService;
        this.otpLoginService = otpLoginService;
    }

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody Map<String, String> req) {
        String fullName = req.getOrDefault("fullName", "").trim();
        String email = req.getOrDefault("email", "").trim().toLowerCase();
        String phone = normalizePhone(req.getOrDefault("phone", ""));

        if (fullName.isEmpty() || email.isEmpty() || phone.isEmpty()) {
            throw new IllegalArgumentException("Full name, email, and a valid international phone number are required.");
        }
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
        user.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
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

        return Map.of("message", "Registration submitted. Sign in using an email, SMS, or WhatsApp one-time code.", "userId", saved.getId());
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> req) {
        throw new IllegalArgumentException("Password-only sign-in is disabled. Use the OTP sign-in flow.");
    }

    @GetMapping("/otp/channels")
    public Map<String, Object> otpChannels() { return otpLoginService.channelStatus(); }

    @GetMapping("/otp/captcha")
    public Map<String, String> captcha() { return otpLoginService.newCaptcha(); }

    @PostMapping("/otp/request")
    public Map<String, Object> requestOtp(@RequestBody Map<String, String> req) {
        return otpLoginService.requestCode(req);
    }

    @PostMapping("/otp/verify")
    public Map<String, Object> verifyOtp(@RequestBody Map<String, String> req) {
        return otpLoginService.verifyCode(req);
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
