package com.smartkrishi.service;

import com.smartkrishi.entity.ActivityLog;
import com.smartkrishi.entity.LoginOtpChallenge;
import com.smartkrishi.entity.User;
import com.smartkrishi.repository.ActivityLogRepository;
import com.smartkrishi.repository.LoginOtpChallengeRepository;
import com.smartkrishi.repository.UserRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class OtpLoginService {
    private static final Set<String> STAFF_ROLES = Set.of("ADMIN", "DISTRICT_OFFICER", "AGRONOMIST", "FIELD_OFFICER");
    private static final SecureRandom RANDOM = new SecureRandom();
    private final Map<String, Captcha> captchas = new ConcurrentHashMap<>();
    private final Map<String, FailureWindow> passwordFailures = new ConcurrentHashMap<>();

    private final UserRepository users;
    private final LoginOtpChallengeRepository challenges;
    private final ActivityLogRepository activities;
    private final AuthTokenService tokens;
    private final BCryptPasswordEncoder passwordEncoder;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final RestClient twilio = RestClient.create();
    private final String mailHost;
    private final String mailFrom;
    private final String twilioAccountSid;
    private final String twilioAuthToken;
    private final String twilioVerifyServiceSid;

    public OtpLoginService(UserRepository users,
                           LoginOtpChallengeRepository challenges,
                           ActivityLogRepository activities,
                           AuthTokenService tokens,
                           BCryptPasswordEncoder passwordEncoder,
                           ObjectProvider<JavaMailSender> mailSenderProvider,
                           @Value("${spring.mail.host:}") String mailHost,
                           @Value("${SMARTKRISHI_MAIL_FROM:}") String mailFrom,
                           @Value("${TWILIO_ACCOUNT_SID:}") String twilioAccountSid,
                           @Value("${TWILIO_AUTH_TOKEN:}") String twilioAuthToken,
                           @Value("${TWILIO_VERIFY_SERVICE_SID:}") String twilioVerifyServiceSid) {
        this.users = users;
        this.challenges = challenges;
        this.activities = activities;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.mailSenderProvider = mailSenderProvider;
        this.mailHost = clean(mailHost);
        this.mailFrom = clean(mailFrom);
        this.twilioAccountSid = clean(twilioAccountSid);
        this.twilioAuthToken = clean(twilioAuthToken);
        this.twilioVerifyServiceSid = clean(twilioVerifyServiceSid);
    }

    public Map<String, Object> requestCode(Map<String, String> req) {
        String portal = clean(req.get("portal")).toUpperCase(Locale.ROOT);
        String channel = clean(req.get("channel")).toUpperCase(Locale.ROOT);
        String role = clean(req.get("staffRole")).toUpperCase(Locale.ROOT);
        String loginId = clean(req.get("identifier"));
        if (!Set.of("FARMER", "ADMIN").contains(portal)) throw new IllegalArgumentException("Choose Farmer or Admin sign-in.");
        if (!Set.of("EMAIL", "SMS", "WHATSAPP").contains(channel)) throw new IllegalArgumentException("Choose email, SMS, or WhatsApp OTP.");
        if (loginId.isBlank()) throw new IllegalArgumentException("Enter your email address or mobile number.");

        User user = findUser(loginId, channel, portal);
        if (user == null || !Boolean.TRUE.equals(user.getActive()) || Boolean.TRUE.equals(user.getDeleted())) {
            throw new IllegalArgumentException("No active account was found for those sign-in details.");
        }

        if ("FARMER".equals(portal)) {
            if (!"FARMER".equalsIgnoreCase(user.getRole())) throw new IllegalArgumentException("Use the Admin portal for this account.");
        } else {
            String userRole = user.getRole().toUpperCase(Locale.ROOT);
            if (!STAFF_ROLES.contains(userRole)) throw new IllegalArgumentException("This account is not an administrator or employee.");
            if (!role.isBlank() && !role.equals("AUTO") && !role.equals(userRole)) throw new IllegalArgumentException("The selected staff role does not match this account.");
            String password = req.getOrDefault("password", "");
            String key = loginId.toLowerCase(Locale.ROOT);
            FailureWindow window = passwordFailures.get(key);
            if (window != null && window.lockedUntil > System.currentTimeMillis())
                throw new IllegalArgumentException("Too many failed sign-in attempts. Try again after 15 minutes.");
            verifyCaptcha(req);
            if (password.isBlank() || !passwordEncoder.matches(password, user.getPasswordHash())) {
                passwordFailures.compute(key, (ignored, current) -> {
                    FailureWindow w = current == null || current.startedAt < System.currentTimeMillis() - 15 * 60_000L ? new FailureWindow() : current;
                    if (++w.failures >= 5) w.lockedUntil = System.currentTimeMillis() + 15 * 60_000L;
                    return w;
                });
                activities.save(new ActivityLog(user.getFullName(), user.getRole(), "LOGIN_FAILED", "Admin password verification failed"));
                throw new IllegalArgumentException("Invalid sign-in details.");
            }
            passwordFailures.remove(key);
        }

        String destination = "EMAIL".equals(channel) ? user.getEmail().trim().toLowerCase(Locale.ROOT) : normalizePhone(user.getPhone());
        ensureChannelConfigured(channel, destination);
        if (challenges.countByDestinationAndCreatedAtAfter(destination, LocalDateTime.now().minusHours(1)) >= 5) {
            throw new IllegalArgumentException("Too many OTP requests. Wait before requesting another code.");
        }
        String otp = "EMAIL".equals(channel) ? String.format("%06d", RANDOM.nextInt(1_000_000)) : null;
        String challengeId = UUID.randomUUID().toString();
        if (otp != null) sendEmailCode(destination, otp, "ADMIN".equals(portal));
        else sendTwilioCode(destination, channel);

        LoginOtpChallenge challenge = new LoginOtpChallenge();
        challenge.setId(challengeId);
        challenge.setUser(user);
        challenge.setDestination(destination);
        challenge.setChannel(channel);
        challenge.setCodeHash(otp == null ? null : passwordEncoder.encode(otp));
        challenge.setCreatedAt(LocalDateTime.now());
        challenge.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        challenges.save(challenge);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("challengeId", challengeId);
        response.put("maskedDestination", mask(destination, "EMAIL".equals(channel)));
        response.put("expiresInSeconds", 300);
        response.put("message", "A one-time code was sent to " + mask(destination, "EMAIL".equals(channel)) + ".");
        return response;
    }

    public Map<String, Object> verifyCode(Map<String, String> req) {
        String id = clean(req.get("challengeId"));
        String code = clean(req.get("code"));
        LoginOtpChallenge challenge = challenges.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("This sign-in code has expired. Request a new code."));
        if (challenge.isConsumed() || challenge.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("This sign-in code has expired. Request a new code.");
        }
        if (challenge.getAttempts() >= 5) throw new IllegalArgumentException("Too many incorrect codes. Request a new code.");

        boolean approved;
        if ("EMAIL".equals(challenge.getChannel())) {
            approved = code.matches("\\d{6}") && passwordEncoder.matches(code, challenge.getCodeHash());
        } else {
            approved = verifyTwilioCode(challenge.getDestination(), challenge.getChannel(), code);
        }
        if (!approved) {
            challenge.setAttempts(challenge.getAttempts() + 1);
            challenges.save(challenge);
            throw new IllegalArgumentException("Invalid or expired one-time code.");
        }

        challenge.setConsumed(true);
        challenges.save(challenge);
        User user = challenge.getUser();
        if (!Boolean.TRUE.equals(user.getActive()) || Boolean.TRUE.equals(user.getDeleted())) {
            throw new IllegalArgumentException("This account is inactive. Contact the administrator.");
        }
        activities.save(new ActivityLog(user.getFullName(), user.getRole(), "LOGIN", user.getFullName() + " signed in using " + challenge.getChannel() + " OTP"));
        return Map.of("token", tokens.createToken(user), "user", user, "message", "Sign-in successful");
    }

    public Map<String, Object> channelStatus() {
        return Map.of("email", !mailHost.isBlank() && !mailFrom.isBlank() && mailSenderProvider.getIfAvailable() != null,
                "sms", twilioConfigured(), "whatsapp", twilioConfigured());
    }

    public Map<String, String> newCaptcha() {
        long now=System.currentTimeMillis();
        captchas.entrySet().removeIf(entry->entry.getValue().expiresAt<now);
        passwordFailures.entrySet().removeIf(entry->entry.getValue().startedAt<now-15*60_000L&&entry.getValue().lockedUntil<now);
        int a = 2 + RANDOM.nextInt(8), b = 1 + RANDOM.nextInt(9);
        String id = UUID.randomUUID().toString();
        captchas.put(id, new Captcha(a + b, now + 3 * 60_000L));
        return Map.of("captchaId", id, "question", a + " + " + b + " = ?");
    }

    private void verifyCaptcha(Map<String, String> req) {
        String id = clean(req.get("captchaId"));
        Captcha challenge = captchas.remove(id);
        if (challenge == null || challenge.expiresAt < System.currentTimeMillis())
            throw new IllegalArgumentException("Complete the refreshed security check.");
        try {
            if (Integer.parseInt(clean(req.get("captchaAnswer"))) != challenge.answer)
                throw new IllegalArgumentException("The security check answer is incorrect.");
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Enter the answer to the security check.");
        }
    }

    private User findUser(String loginId, String channel, String portal) {
        if ("EMAIL".equals(channel)) {
            if (!loginId.contains("@")) {
                if ("ADMIN".equals(portal)) return users.findByEmployeeIdIgnoreCase(loginId).orElse(null);
                throw new IllegalArgumentException("Enter the email address on the account.");
            }
            return users.findByEmailIgnoreCase(loginId).orElse(null);
        }
        String phone = normalizePhone(loginId);
        User user = users.findByPhone(phone).orElse(null);
        if (user == null) user = users.findFirstByPhoneEndsWith(phone.substring(Math.max(0, phone.length() - 10))).orElse(null);
        return user;
    }

    private void ensureChannelConfigured(String channel, String destination) {
        if ("EMAIL".equals(channel)) {
            if (mailHost.isBlank() || mailFrom.isBlank() || mailSenderProvider.getIfAvailable() == null)
                throw new IllegalStateException("Email OTP delivery is not configured. Add the SMTP mail settings to the service environment.");
            return;
        }
        if (!twilioConfigured()) throw new IllegalStateException("SMS and WhatsApp OTP delivery are not configured. Add the Twilio Verify settings to the service environment.");
        normalizePhone(destination);
    }

    private void sendEmailCode(String destination, String code, boolean admin) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(destination);
        message.setSubject(admin ? "Smart Krishi admin sign-in code" : "Smart Krishi sign-in code");
        message.setText("Your Smart Krishi one-time sign-in code is " + code + ". It expires in 5 minutes. Do not share it with anyone.");
        mailSenderProvider.getObject().send(message);
    }

    private void sendTwilioCode(String destination, String channel) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("To", destination);
        form.add("Channel", "SMS".equals(channel) ? "sms" : "whatsapp");
        twilio.post().uri("https://verify.twilio.com/v2/Services/{service}/Verifications", twilioVerifyServiceSid)
                .headers(headers -> headers.setBasicAuth(twilioAccountSid, twilioAuthToken))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve().toBodilessEntity();
    }

    private boolean verifyTwilioCode(String destination, String channel, String code) {
        if (!code.matches("\\d{4,10}")) return false;
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("To", destination);
        form.add("Code", code);
        Map<?, ?> response = twilio.post().uri("https://verify.twilio.com/v2/Services/{service}/VerificationCheck", twilioVerifyServiceSid)
                .headers(headers -> headers.setBasicAuth(twilioAccountSid, twilioAuthToken))
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve().body(Map.class);
        return response != null && "approved".equalsIgnoreCase(String.valueOf(response.get("status")));
    }

    private boolean twilioConfigured() {
        return !twilioAccountSid.isBlank() && !twilioAuthToken.isBlank() && !twilioVerifyServiceSid.isBlank();
    }

    private String normalizePhone(String value) {
        String raw = clean(value);
        String normalized = raw.replaceAll("[\\s()\\-]", "");
        if (normalized.matches("\\d{10}")) normalized = "+91" + normalized;
        if (!normalized.matches("\\+[1-9]\\d{7,14}")) throw new IllegalArgumentException("Use an international phone number such as +919876543210.");
        return normalized;
    }

    private String mask(String destination, boolean email) {
        if (email) {
            int at = destination.indexOf('@');
            if (at < 1) return "your email";
            return destination.substring(0, 1) + "***" + destination.substring(at);
        }
        String digits = destination.replaceAll("\\D", "");
        return "+" + digits.substring(0, Math.min(2, digits.length())) + "*******" + digits.substring(Math.max(2, digits.length() - 2));
    }

    private static String clean(String value) { return value == null ? "" : value.trim(); }

    private static class Captcha { final int answer; final long expiresAt; Captcha(int answer, long expiresAt) { this.answer = answer; this.expiresAt = expiresAt; } }
    private static class FailureWindow { final long startedAt = System.currentTimeMillis(); int failures; long lockedUntil; }
}
