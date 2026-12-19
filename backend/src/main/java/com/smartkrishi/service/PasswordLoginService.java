package com.smartkrishi.service;

import com.smartkrishi.entity.ActivityLog;
import com.smartkrishi.entity.User;
import com.smartkrishi.repository.ActivityLogRepository;
import com.smartkrishi.repository.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PasswordLoginService {
    private static final Set<String> STAFF_ROLES = Set.of("ADMIN", "DISTRICT_OFFICER", "AGRONOMIST", "FIELD_OFFICER");
    private final Map<String, FailureWindow> failures = new ConcurrentHashMap<>();

    private final UserRepository users;
    private final ActivityLogRepository activities;
    private final AuthTokenService tokens;
    private final BCryptPasswordEncoder passwordEncoder;

    public PasswordLoginService(UserRepository users, ActivityLogRepository activities,
                                AuthTokenService tokens, BCryptPasswordEncoder passwordEncoder) {
        this.users = users;
        this.activities = activities;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
    }

    public Map<String, Object> login(Map<String, String> req) {
        String portal = clean(req.get("portal")).toUpperCase(Locale.ROOT);
        String email = clean(req.get("identifier")).toLowerCase(Locale.ROOT);
        String password = req.getOrDefault("password", "");
        if (!Set.of("FARMER", "ADMIN").contains(portal)) throw new IllegalArgumentException("Choose Farmer or Admin sign-in.");
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) throw new IllegalArgumentException("Enter a valid email address.");

        String key = portal + "|" + email;
        long now = System.currentTimeMillis();
        failures.entrySet().removeIf(entry -> entry.getValue().startedAt < now - 15 * 60_000L && entry.getValue().lockedUntil < now);
        FailureWindow current = failures.get(key);
        if (current != null && current.lockedUntil > now)
            throw new IllegalArgumentException("Too many failed sign-in attempts. Try again after 15 minutes.");

        User user = users.findByEmailIgnoreCase(email).orElse(null);
        boolean validRole = user != null && ("FARMER".equals(portal)
                ? "FARMER".equalsIgnoreCase(user.getRole())
                : STAFF_ROLES.contains(user.getRole().toUpperCase(Locale.ROOT)));
        boolean validAccount = validRole && Boolean.TRUE.equals(user.getActive()) && !Boolean.TRUE.equals(user.getDeleted());
        boolean validPassword = validAccount && user.getPasswordHash() != null && passwordEncoder.matches(password, user.getPasswordHash());
        if (!validPassword) {
            failures.compute(key, (ignored, previous) -> {
                FailureWindow next = previous == null || previous.startedAt < now - 15 * 60_000L ? new FailureWindow(now) : previous;
                if (++next.count >= 5) next.lockedUntil = now + 15 * 60_000L;
                return next;
            });
            if (user != null) activities.save(new ActivityLog(user.getFullName(), user.getRole(), "LOGIN_FAILED", "Password sign-in failed"));
            throw new IllegalArgumentException("Invalid email or password for this sign-in portal.");
        }

        failures.remove(key);
        activities.save(new ActivityLog(user.getFullName(), user.getRole(), "LOGIN", user.getFullName() + " signed in with email and password"));
        boolean rememberDevice = Boolean.parseBoolean(req.getOrDefault("rememberDevice", "false"));
        return Map.of("token", tokens.createToken(user, rememberDevice), "user", user, "message", "Sign-in successful");
    }

    private static String clean(String value) { return value == null ? "" : value.trim(); }

    private static final class FailureWindow {
        private final long startedAt;
        private int count;
        private long lockedUntil;
        private FailureWindow(long startedAt) { this.startedAt = startedAt; }
    }
}
