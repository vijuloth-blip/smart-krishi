package com.smartkrishi.controller;

import com.smartkrishi.entity.ActivityLog;
import com.smartkrishi.entity.User;
import com.smartkrishi.repository.ActivityLogRepository;
import com.smartkrishi.repository.UserRepository;
import com.smartkrishi.service.AuthTokenService;
import com.smartkrishi.service.PasswordLoginService;
import com.smartkrishi.service.BhashiniTranslationService;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Base64;
import java.util.Iterator;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private static final int MAX_PROFILE_PHOTO_BYTES = 350 * 1024;
    private static final String PROFILE_PHOTO_PREFIX = "data:image/jpeg;base64,";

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
        String farmerId = req.getOrDefault("farmerId", "").trim();
        String acreageText = req.getOrDefault("totalAcreage", "").trim();

        if (fullName.isEmpty() || email.isEmpty() || phone.isEmpty() || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("Enter your name, a valid email address, and a valid international phone number.");
        }
        if (password.length() < 12) throw new IllegalArgumentException("Password must be at least 12 characters.");
        if (!farmerId.isBlank() && userRepository.existsByFarmerIdIgnoreCase(farmerId)) {
            throw new IllegalArgumentException("That Farmer ID is already linked to an account.");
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
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole("FARMER");
        user.setVillage(req.getOrDefault("village", ""));
        user.setTaluk(req.getOrDefault("taluk", ""));
        user.setDistrict(req.getOrDefault("district", ""));
        user.setState(req.getOrDefault("state", ""));
        user.setFarmerId(farmerId.isBlank() ? null : farmerId);
        user.setPreferredLanguage(normalizeLanguage(req.getOrDefault("preferredLanguage", "English")));
        if (!acreageText.isBlank()) {
            try {
                BigDecimal acreage = new BigDecimal(acreageText);
                if (acreage.signum() < 0 || acreage.compareTo(new BigDecimal("1000000")) > 0) {
                    throw new IllegalArgumentException("Enter total acreage between 0 and 1,000,000.");
                }
                user.setTotalAcreage(acreage);
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Enter a valid total acreage.");
            }
        }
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

    @PatchMapping("/language")
    public Map<String, String> saveLanguage(@RequestHeader("X-Auth-Token") String token,
                                            @RequestBody Map<String, String> body) {
        User user = authTokenService.requireUser(token);
        String language = normalizeLanguage(body.get("language"));
        user.setPreferredLanguage(language);
        userRepository.save(user);
        activityLogRepository.save(new ActivityLog(user.getFullName(), user.getRole(), "LANGUAGE_PREFERENCE",
                "Changed interface language to " + language));
        return Map.of("preferredLanguage", language);
    }

    @GetMapping("/profile-photo")
    public Map<String, String> profilePhoto(@RequestHeader("X-Auth-Token") String token) {
        User user = authTokenService.requireUser(token);
        return Map.of("profilePhoto", user.getProfilePhotoData() == null ? "" : user.getProfilePhotoData());
    }

    @PostMapping("/profile-photo")
    public Map<String, String> saveProfilePhoto(@RequestHeader("X-Auth-Token") String token,
                                                @RequestBody Map<String, String> req) {
        User user = authTokenService.requireUser(token);
        user.setProfilePhotoData(validateProfilePhoto(req.get("profilePhoto")));
        userRepository.save(user);
        activityLogRepository.save(new ActivityLog(user.getFullName(), user.getRole(),
                "PROFILE_PHOTO_UPDATED", "Updated their profile photo"));
        return Map.of("message", "Profile photo saved.", "profilePhoto", user.getProfilePhotoData());
    }

    @DeleteMapping("/profile-photo")
    public Map<String, String> removeProfilePhoto(@RequestHeader("X-Auth-Token") String token) {
        User user = authTokenService.requireUser(token);
        user.setProfilePhotoData(null);
        userRepository.save(user);
        activityLogRepository.save(new ActivityLog(user.getFullName(), user.getRole(),
                "PROFILE_PHOTO_REMOVED", "Removed their profile photo"));
        return Map.of("message", "Profile photo removed.");
    }

    private String validateProfilePhoto(String photoData) {
        if (photoData == null || !photoData.startsWith(PROFILE_PHOTO_PREFIX)) {
            throw new IllegalArgumentException("Choose a valid photo to upload.");
        }
        String encoded = photoData.substring(PROFILE_PHOTO_PREFIX.length());
        if (encoded.length() > (MAX_PROFILE_PHOTO_BYTES * 4L / 3L) + 8) {
            throw new IllegalArgumentException("Photo is too large. Choose another image.");
        }

        final byte[] imageBytes;
        try {
            imageBytes = Base64.getDecoder().decode(encoded);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("The selected photo could not be read.");
        }
        if (imageBytes.length == 0 || imageBytes.length > MAX_PROFILE_PHOTO_BYTES) {
            throw new IllegalArgumentException("Photo must be smaller than 350 KB after resizing.");
        }

        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(imageBytes))) {
            if (input == null) throw new IllegalArgumentException("Choose a valid JPEG photo.");
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new IllegalArgumentException("Choose a valid JPEG photo.");
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                if (!"JPEG".equalsIgnoreCase(reader.getFormatName())) {
                    throw new IllegalArgumentException("Photo must be a JPEG image.");
                }
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width < 1 || height < 1 || width > 1024 || height > 1024 || reader.read(0) == null) {
                    throw new IllegalArgumentException("Photo dimensions must be 1024 × 1024 pixels or smaller.");
                }
            } finally {
                reader.dispose();
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException("Choose a valid JPEG photo.");
        }
        return PROFILE_PHOTO_PREFIX + Base64.getEncoder().encodeToString(imageBytes);
    }

    private String normalizePhone(String value) {
        String normalized = value == null ? "" : value.trim().replaceAll("[\\s()\\-]", "");
        if (normalized.matches("\\d{10}")) normalized = "+91" + normalized;
        if (!normalized.matches("\\+[1-9]\\d{7,14}")) return "";
        return normalized;
    }

    private String normalizeLanguage(String value) {
        String language = value == null ? "" : value.trim();
        return BhashiniTranslationService.LANGUAGES.values().stream()
                .filter(name -> name.equalsIgnoreCase(language))
                .findFirst().orElse("English");
    }
}
