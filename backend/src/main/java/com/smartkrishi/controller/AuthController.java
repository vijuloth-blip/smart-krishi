package com.smartkrishi.controller;

import com.smartkrishi.entity.ActivityLog;
import com.smartkrishi.entity.User;
import com.smartkrishi.repository.ActivityLogRepository;
import com.smartkrishi.repository.UserRepository;
import com.smartkrishi.service.AuthTokenService;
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

    public AuthController(UserRepository userRepository,
                          ActivityLogRepository activityLogRepository,
                          BCryptPasswordEncoder passwordEncoder,
                          AuthTokenService authTokenService) {
        this.userRepository = userRepository;
        this.activityLogRepository = activityLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.authTokenService = authTokenService;
    }

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody Map<String, String> req) {
        String fullName = req.getOrDefault("fullName", "").trim();
        String email = req.getOrDefault("email", "").trim().toLowerCase();
        String phone = req.getOrDefault("phone", "").trim();
        String password = req.getOrDefault("password", "");

        if (fullName.isEmpty() || email.isEmpty() || phone.isEmpty() || password.length() < 6) {
            throw new IllegalArgumentException("Full name, email, phone, and password (min 6 chars) are required.");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("An account with this email already exists.");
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

        User saved = userRepository.save(user);
        activityLogRepository.save(new ActivityLog(saved.getFullName(), "FARMER", "REGISTER",
                "New farmer registered from " + saved.getDistrict() + ", " + saved.getState()));

        String token = authTokenService.createToken(saved);
        return Map.of("token", token, "user", saved, "message", "Registration successful");
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> req) {
        String email = req.getOrDefault("email", "").trim().toLowerCase();
        String password = req.getOrDefault("password", "");
        String expectedRole = req.getOrDefault("expectedRole", "").trim().toUpperCase();

        if (!expectedRole.isEmpty() && !expectedRole.equals("ADMIN") && !expectedRole.equals("FARMER")) {
            throw new IllegalArgumentException("Choose either Admin or Raitha sign-in.");
        }

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password."));

        if (Boolean.TRUE.equals(user.getDeleted())) {
            throw new IllegalArgumentException("Your account is temporarily deleted. Please contact admin to restore it.");
        }
        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new IllegalArgumentException("Your account is deactivated. Please contact admin.");
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password.");
        }
        if (!expectedRole.isEmpty() && !expectedRole.equalsIgnoreCase(user.getRole())) {
            throw new IllegalArgumentException(expectedRole.equals("ADMIN")
                    ? "This account is not an administrator. Choose Raitha sign-in."
                    : "This account is not a farmer account. Choose Admin sign-in.");
        }

        String token = authTokenService.createToken(user);
        activityLogRepository.save(new ActivityLog(user.getFullName(), user.getRole(), "LOGIN",
                user.getFullName() + " logged into Smart Krishi"));
        return Map.of("token", token, "user", user, "message", "Login successful");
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
}
