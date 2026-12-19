package com.smartkrishi.service;

import com.smartkrishi.entity.AuthSession;
import com.smartkrishi.entity.User;
import com.smartkrishi.repository.AuthSessionRepository;
import com.smartkrishi.repository.UserRepository;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthTokenService {
    private static final long IDLE_TIMEOUT_MILLIS = 30 * 60 * 1000L;
    private static final long REMEMBERED_SESSION_DAYS = 365;
    private static final long PERSISTED_SESSION_TOUCH_MINUTES = 30;
    private final Map<String, TokenEntry> tokenToUserId = new ConcurrentHashMap<>();
    private final SecureRandom secureRandom = new SecureRandom();
    private final UserRepository userRepository;
    private final AuthSessionRepository authSessionRepository;

    public AuthTokenService(UserRepository userRepository, AuthSessionRepository authSessionRepository) {
        this.userRepository = userRepository;
        this.authSessionRepository = authSessionRepository;
    }

    public String createToken(User user) {
        return createToken(user, false);
    }

    public String createToken(User user, boolean rememberDevice) {
        byte[] random = new byte[32];
        secureRandom.nextBytes(random);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        if (rememberDevice) {
            LocalDateTime now = LocalDateTime.now();
            authSessionRepository.deleteByExpiresAtBefore(now);
            authSessionRepository.save(new AuthSession(hashToken(token), user.getId(), now,
                    now.plusDays(REMEMBERED_SESSION_DAYS)));
        } else {
            tokenToUserId.put(token, new TokenEntry(user.getId(), System.currentTimeMillis() + IDLE_TIMEOUT_MILLIS));
        }
        return token;
    }

    public void invalidateToken(String token) {
        if (token != null) {
            tokenToUserId.remove(token);
            authSessionRepository.deleteByTokenHash(hashToken(token));
        }
    }

    public void invalidateUserTokens(Long userId) {
        if (userId != null) {
            tokenToUserId.entrySet().removeIf(entry -> userId.equals(entry.getValue().userId));
            authSessionRepository.deleteByUserId(userId);
        }
    }

    public User requireUser(String token) {
        if (token == null || token.isBlank()) {
            throw new SecurityException("Authentication token is missing. Please log in.");
        }
        TokenEntry entry = tokenToUserId.get(token);
        if (entry != null) {
            if (entry.expiresAt < System.currentTimeMillis()) {
                tokenToUserId.remove(token);
                throw new SecurityException("Session expired or invalid token. Please log in again.");
            }
            User user = loadActiveUser(entry.userId);
            entry.expiresAt = System.currentTimeMillis() + IDLE_TIMEOUT_MILLIS;
            return user;
        }

        AuthSession session = authSessionRepository.findByTokenHash(hashToken(token)).orElse(null);
        if (session == null) {
            throw new SecurityException("Session expired or invalid token. Please log in again.");
        }
        LocalDateTime now = LocalDateTime.now();
        if (session.getExpiresAt().isBefore(now)) {
            authSessionRepository.deleteByTokenHash(session.getTokenHash());
            throw new SecurityException("Your saved sign-in expired. Please sign in again.");
        }

        User user;
        try {
            user = loadActiveUser(session.getUserId());
        } catch (SecurityException ex) {
            authSessionRepository.deleteByTokenHash(session.getTokenHash());
            throw ex;
        }

        if (session.getLastSeenAt().isBefore(now.minusMinutes(PERSISTED_SESSION_TOUCH_MINUTES))) {
            session.setLastSeenAt(now);
            session.setExpiresAt(now.plusDays(REMEMBERED_SESSION_DAYS));
            authSessionRepository.save(session);
        }
        return user;
    }

    private User loadActiveUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new SecurityException("User account not found."));
        if (Boolean.TRUE.equals(user.getDeleted())) {
            throw new SecurityException("Your account is temporarily deleted. Contact administrator.");
        }
        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new SecurityException("Your account is deactivated. Contact administrator.");
        }
        return user;
    }

    private String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable.", ex);
        }
    }

    public User requireAdmin(String token) {
        User user = requireUser(token);
        if (!Set.of("ADMIN", "DISTRICT_OFFICER", "AGRONOMIST", "FIELD_OFFICER").contains(user.getRole().toUpperCase(java.util.Locale.ROOT))) {
            throw new SecurityException("Administrator privileges required.");
        }
        return user;
    }

    public User requireSuperAdmin(String token) {
        User user = requireAdmin(token);
        if (!"ADMIN".equalsIgnoreCase(user.getRole())) throw new SecurityException("Super Admin privileges are required.");
        return user;
    }

    private static final class TokenEntry {
        private final Long userId;
        private volatile long expiresAt;
        private TokenEntry(Long userId,long expiresAt){this.userId=userId;this.expiresAt=expiresAt;}
    }
}
