package com.jobconnect.util;

import com.jobconnect.model.OtpChallenge;
import com.jobconnect.model.OtpPurpose;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OtpUtilTest {

    private static final String TEST_SECRET = "unit-test-hmac-secret-key-2026";

    @Test
    void generateSixDigitOtpProducesZeroPaddedNumericCode() {
        for (int i = 0; i < 50; i++) {
            String otp = OtpUtil.generateSixDigitOtp();
            assertTrue(otp.matches("^\\d{6}$"), "OTP must always be 6 digits: " + otp);
        }
    }

    @Test
    void hmacBindsUserIdAndPurposeAndDoesNotStorePlainOtp() {
        String otp = "048291";
        String hmac = OtpUtil.computeHmac(10L, OtpPurpose.REGISTRATION, otp, TEST_SECRET);

        assertEquals(64, hmac.length());
        assertNotEquals(otp, hmac);
        assertTrue(OtpUtil.matchesHmac(10L, OtpPurpose.REGISTRATION, otp, hmac, TEST_SECRET));
        assertFalse(OtpUtil.matchesHmac(10L, OtpPurpose.REGISTRATION, "999999", hmac, TEST_SECRET));
        assertFalse(OtpUtil.matchesHmac(11L, OtpPurpose.REGISTRATION, otp, hmac, TEST_SECRET));
        assertFalse(OtpUtil.matchesHmac(10L, OtpPurpose.PASSWORD_RESET, otp, hmac, TEST_SECRET));
    }

    @Test
    void otpExpiresAtFiveMinutes() {
        Instant created = Instant.parse("2026-12-10T10:00:00Z");
        OtpChallenge challenge = new OtpChallenge();
        challenge.setCreatedAt(created);
        challenge.setExpiresAt(created.plusSeconds(300));

        assertFalse(OtpUtil.isExpired(challenge, created.plusSeconds(299)));
        assertTrue(OtpUtil.isExpired(challenge, created.plusSeconds(300)));
        assertTrue(OtpUtil.isExpired(challenge, created.plusSeconds(360)));
    }

    @Test
    void attemptLimitEnforcesMaximumFiveWrongAttempts() {
        OtpChallenge challenge = new OtpChallenge();
        challenge.setAttemptCount(4);
        assertFalse(OtpUtil.hasExceededMaxAttempts(challenge));

        challenge.setAttemptCount(5);
        assertTrue(OtpUtil.hasExceededMaxAttempts(challenge));
    }

    @Test
    void resendCooldownEnforcesSixtySeconds() {
        Instant created = Instant.parse("2026-12-10T10:00:00Z");
        OtpChallenge latest = new OtpChallenge();
        latest.setCreatedAt(created);

        assertEquals(60, OtpUtil.getRemainingCooldownSeconds(latest, created));
        assertEquals(15, OtpUtil.getRemainingCooldownSeconds(latest, created.plusSeconds(45)));
        assertEquals(0, OtpUtil.getRemainingCooldownSeconds(latest, created.plusSeconds(60)));
    }
}
