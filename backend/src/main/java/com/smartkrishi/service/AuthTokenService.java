package com.smartkrishi.service;

import com.smartkrishi.entity.User;
import com.smartkrishi.repository.UserRepository;
import org.springframework.stereotype.Service;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthTokenService {
    private static final long IDLE_TIMEOUT_MILLIS = 30 * 60 * 1000L;
    private final Map<String, TokenEntry> tokenToUserId = new ConcurrentHashMap<>();
    private final UserRepository userRepository;

    public AuthTokenService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public String createToken(User user) {
        String token = UUID.randomUUID().toString().replace("-", "");
        tokenToUserId.put(token, new TokenEntry(user.getId(), System.currentTimeMillis() + IDLE_TIMEOUT_MILLIS));
        return token;
    }

    public void invalidateToken(String token) {
        if (token != null) {
            tokenToUserId.remove(token);
        }
    }

    public void invalidateUserTokens(Long userId) {
        if (userId != null) {
            tokenToUserId.entrySet().removeIf(entry -> userId.equals(entry.getValue().userId));
        }
    }

    public User requireUser(String token) {
        if (token == null || token.isBlank()) {
            throw new SecurityException("Authentication token is missing. Please log in.");
        }
        TokenEntry entry = tokenToUserId.get(token);
        if (entry == null || entry.expiresAt < System.currentTimeMillis()) {
            tokenToUserId.remove(token);
            throw new SecurityException("Session expired or invalid token. Please log in again.");
        }
        User user = userRepository.findById(entry.userId)
                .orElseThrow(() -> new SecurityException("User account not found."));
        if (Boolean.TRUE.equals(user.getDeleted())) {
            throw new SecurityException("Your account is temporarily deleted. Contact administrator.");
        }
        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new SecurityException("Your account is deactivated. Contact administrator.");
        }
        entry.expiresAt = System.currentTimeMillis() + IDLE_TIMEOUT_MILLIS;
        return user;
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
