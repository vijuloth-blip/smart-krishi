package com.smartkrishi.controller;

import com.smartkrishi.entity.ActivityLog;
import com.smartkrishi.entity.User;
import com.smartkrishi.repository.ActivityLogRepository;
import com.smartkrishi.repository.UserRepository;
import com.smartkrishi.service.AppSecuritySettings;
import com.smartkrishi.service.AuthTokenService;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth/app-pin")
public class AppPinAuthController {
    private static final int MAX_ATTEMPTS = 5;
    private static final long LOCK_MILLIS = Duration.ofMinutes(15).toMillis();

    private final UserRepository users;
    private final AuthTokenService tokens;
    private final BCryptPasswordEncoder passwords;
    private final AppSecuritySettings settings;
    private final ActivityLogRepository activities;
    private final ConcurrentHashMap<String, Attempts> attemptsByEmail = new ConcurrentHashMap<>();

    public AppPinAuthController(UserRepository users, AuthTokenService tokens,
                                BCryptPasswordEncoder passwords, AppSecuritySettings settings,
                                ActivityLogRepository activities) {
        this.users = users;
        this.tokens = tokens;
        this.passwords = passwords;
        this.settings = settings;
        this.activities = activities;
    }

    @GetMapping("/status")
    public Map<String, Object> status(@RequestHeader("X-Auth-Token") String token) {
        User user = tokens.requireUser(token);
        return Map.of("pinLoginEnabled", settings.isAppPinEnabled(),
                "hasPin", "FARMER".equalsIgnoreCase(user.getRole()) && user.getAppPinHash() != null,
                "allowedPinLengths", new int[]{4, 6});
    }

    @PostMapping("/setup")
    public Map<String, String> setup(@RequestHeader("X-Auth-Token") String token,
                                    @RequestBody Map<String, String> body) {
        User farmer = tokens.requireUser(token);
        requireFarmer(farmer);
        if (!settings.isAppPinEnabled()) throw new IllegalArgumentException("Mobile app PIN sign-in is disabled by your administrator.");
        String pin = body.get("pin");
        if (pin == null) pin = "";
        if (!pin.matches("(?:\\d{4}|\\d{6})")) throw new IllegalArgumentException("Choose a 4-digit or 6-digit PIN.");
        farmer.setAppPinHash(passwords.encode(pin));
        users.save(farmer);
        activities.save(new ActivityLog(farmer.getFullName(), farmer.getRole(), "APP_PIN_SET", "Set or updated their mobile app PIN"));
        return Map.of("message", "App PIN saved.");
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> body) {
        if (!settings.isAppPinEnabled()) throw new IllegalArgumentException("Mobile app PIN sign-in is disabled. Sign in with your email and password.");
        String email = body.get("email");
        String pin = body.get("pin");
        email = email == null ? "" : email.trim().toLowerCase(java.util.Locale.ROOT);
        pin = pin == null ? "" : pin;
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") || !pin.matches("(?:\\d{4}|\\d{6})")) {
            throw new IllegalArgumentException("Enter your account email and 4-digit or 6-digit PIN.");
        }

        Attempts attempts = attemptsByEmail.computeIfAbsent(email, ignored -> new Attempts());
        synchronized (attempts) {
            if (attempts.lockedUntil > System.currentTimeMillis()) {
                throw new IllegalArgumentException("Too many incorrect PIN attempts. Try again in 15 minutes or use email and password.");
            }
            if (attempts.lockedUntil != 0) attempts.reset();
        }

        User farmer = users.findByEmailIgnoreCase(email).orElse(null);
        boolean valid = farmer != null && "FARMER".equalsIgnoreCase(farmer.getRole())
                && Boolean.TRUE.equals(farmer.getActive()) && !Boolean.TRUE.equals(farmer.getDeleted())
                && farmer.getAppPinHash() != null && passwords.matches(pin, farmer.getAppPinHash());
        if (!valid) {
            synchronized (attempts) {
                attempts.failedAttempts++;
                if (attempts.failedAttempts >= MAX_ATTEMPTS) attempts.lockedUntil = System.currentTimeMillis() + LOCK_MILLIS;
            }
            throw new IllegalArgumentException("Email or app PIN is incorrect. You can also sign in with your password.");
        }

        attemptsByEmail.remove(email, attempts);
        String authToken = tokens.createToken(farmer);
        activities.save(new ActivityLog(farmer.getFullName(), farmer.getRole(), "APP_PIN_LOGIN", "Signed in to the mobile app with PIN"));
        return Map.of("token", authToken, "user", farmer, "message", "Signed in successfully.");
    }

    private void requireFarmer(User user) {
        if (!"FARMER".equalsIgnoreCase(user.getRole())) throw new SecurityException("App PIN sign-in is available for farmer accounts only.");
    }

    private static final class Attempts {
        private int failedAttempts;
        private long lockedUntil;
        private void reset() { failedAttempts = 0; lockedUntil = 0; }
    }
}
