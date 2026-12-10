package com.jobconnect.util;

import com.jobconnect.model.OtpChallenge;
import com.jobconnect.model.OtpPurpose;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;

/**
 * Generates 6-digit SecureRandom OTPs, computes HMAC-SHA256 hashes,
 * and evaluates OTP expiry, attempt limits, and resend cooldown rules.
 */
public final class OtpUtil {

    public static final Duration EXPIRY_DURATION = Duration.ofMinutes(5);
    public static final int MAX_WRONG_ATTEMPTS = 5;
    public static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private OtpUtil() {
        // Utility class
    }

    /**
     * Generates a cryptographically random 6-digit OTP (e.g. "048291").
     */
    public static String generateSixDigitOtp() {
        int code = SECURE_RANDOM.nextInt(1_000_000);
        return String.format("%06d", code);
    }

    /**
     * Computes a 64-character hex HMAC-SHA256 hash binding userId, purpose, and plain OTP.
     */
    public static String computeHmac(long userId, OtpPurpose purpose, String plainOtp, String secretKey) {
        if (secretKey == null || secretKey.isBlank()) {
            throw new IllegalArgumentException("OTP secret key must not be blank.");
        }
        if (plainOtp == null || plainOtp.isBlank()) {
            throw new IllegalArgumentException("OTP must not be blank.");
        }
        String payload = userId + ":" + purpose.name() + ":" + plainOtp;
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            SecretKeySpec keySpec = new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM);
            mac.init(keySpec);
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to compute OTP HMAC.", ex);
        }
    }

    /**
     * Constant-time verification comparing candidate plain OTP against stored HMAC hash.
     */
    public static boolean matchesHmac(long userId,
                                      OtpPurpose purpose,
                                      String candidatePlainOtp,
                                      String storedHmac,
                                      String secretKey) {
        if (storedHmac == null || storedHmac.isBlank() || candidatePlainOtp == null) {
            return false;
        }
        String expectedHmac = computeHmac(userId, purpose, candidatePlainOtp, secretKey);
        return MessageDigest.isEqual(
                expectedHmac.getBytes(StandardCharsets.UTF_8),
                storedHmac.getBytes(StandardCharsets.UTF_8)
        );
    }

    public static boolean isExpired(OtpChallenge challenge, Instant now) {
        if (challenge == null || challenge.getExpiresAt() == null) {
            return true;
        }
        return !now.isBefore(challenge.getExpiresAt());
    }

    public static boolean hasExceededMaxAttempts(OtpChallenge challenge) {
        return challenge != null && challenge.getAttemptCount() >= MAX_WRONG_ATTEMPTS;
    }

    /**
     * Returns remaining seconds before another OTP may be sent, or 0 if cooldown elapsed.
     */
    public static long getRemainingCooldownSeconds(OtpChallenge latestChallenge, Instant now) {
        if (latestChallenge == null || latestChallenge.getCreatedAt() == null) {
            return 0;
        }
        Instant allowedAt = latestChallenge.getCreatedAt().plus(RESEND_COOLDOWN);
        if (!now.isBefore(allowedAt)) {
            return 0;
        }
        long millisRemaining = Duration.between(now, allowedAt).toMillis();
        return (millisRemaining + 999) / 1000;
    }
}
