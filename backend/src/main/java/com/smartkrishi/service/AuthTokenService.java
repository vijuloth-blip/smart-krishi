package com.smartkrishi.service;

import com.smartkrishi.entity.User;
import com.smartkrishi.repository.UserRepository;
import org.springframework.stereotype.Service;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthTokenService {
    private final Map<String, Long> tokenToUserId = new ConcurrentHashMap<>();
    private final UserRepository userRepository;

    public AuthTokenService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public String createToken(User user) {
        String token = UUID.randomUUID().toString().replace("-", "");
        tokenToUserId.put(token, user.getId());
        return token;
    }

    public void invalidateToken(String token) {
        if (token != null) {
            tokenToUserId.remove(token);
        }
    }

    public void invalidateUserTokens(Long userId) {
        if (userId != null) {
            tokenToUserId.entrySet().removeIf(entry -> userId.equals(entry.getValue()));
        }
    }

    public User requireUser(String token) {
        if (token == null || token.isBlank()) {
            throw new SecurityException("Authentication token is missing. Please log in.");
        }
        Long userId = tokenToUserId.get(token);
        if (userId == null) {
            throw new SecurityException("Session expired or invalid token. Please log in again.");
        }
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

    public User requireAdmin(String token) {
        User user = requireUser(token);
        if (!"ADMIN".equalsIgnoreCase(user.getRole())) {
            throw new SecurityException("Administrator privileges required.");
        }
        return user;
    }
}
