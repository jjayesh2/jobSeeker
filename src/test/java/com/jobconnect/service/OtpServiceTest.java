package com.jobconnect.service;

import com.jobconnect.dao.OtpDao;
import com.jobconnect.dao.UserDao;
import com.jobconnect.exception.InvalidInputException;
import com.jobconnect.exception.OtpAttemptsExceededException;
import com.jobconnect.exception.OtpExpiredException;
import com.jobconnect.model.OtpChallenge;
import com.jobconnect.model.OtpPurpose;
import com.jobconnect.util.OtpUtil;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OtpServiceTest {

    private static final String SECRET = "test-otp-hmac-secret";
    private static final Instant START = Instant.parse("2026-12-10T10:00:00Z");

    @Test
    void validOtpSucceedsWithinFiveMinutes() {
        InMemoryOtpDao otpDao = new InMemoryOtpDao(buildChallenge("123456", START));
        OtpService service = new OtpService(
                new UserDao(),
                otpDao,
                new EmailService(),
                Clock.fixed(START.plusSeconds(120), ZoneOffset.UTC),
                () -> SECRET
        );

        OtpChallenge verified = service.validateChallengeAndConsumeAttempt(1L, OtpPurpose.REGISTRATION, "123456");
        assertEquals(100L, verified.getId());
    }

    @Test
    void expiredOtpThrowsOtpExpiredExceptionAndInvalidatesChallenge() {
        InMemoryOtpDao otpDao = new InMemoryOtpDao(buildChallenge("123456", START));
        OtpService service = new OtpService(
                new UserDao(),
                otpDao,
                new EmailService(),
                Clock.fixed(START.plusSeconds(301), ZoneOffset.UTC),
                () -> SECRET
        );

        assertThrows(OtpExpiredException.class,
                () -> service.validateChallengeAndConsumeAttempt(1L, OtpPurpose.REGISTRATION, "123456"));
        assertTrue(otpDao.challenge.isInvalidated());
    }

    @Test
    void fiveWrongAttemptsThrowOtpAttemptsExceededAndInvalidateChallenge() {
        InMemoryOtpDao otpDao = new InMemoryOtpDao(buildChallenge("123456", START));
        OtpService service = new OtpService(
                new UserDao(),
                otpDao,
                new EmailService(),
                Clock.fixed(START.plusSeconds(30), ZoneOffset.UTC),
                () -> SECRET
        );

        for (int attempt = 1; attempt <= 4; attempt++) {
            assertThrows(InvalidInputException.class,
                    () -> service.validateChallengeAndConsumeAttempt(1L, OtpPurpose.REGISTRATION, "000000"));
        }
        assertEquals(4, otpDao.challenge.getAttemptCount());

        assertThrows(OtpAttemptsExceededException.class,
                () -> service.validateChallengeAndConsumeAttempt(1L, OtpPurpose.REGISTRATION, "000000"));
        assertEquals(5, otpDao.challenge.getAttemptCount());
        assertTrue(otpDao.challenge.isInvalidated());

        // Even the right OTP fails once max attempts are exceeded
        assertThrows(OtpAttemptsExceededException.class,
                () -> service.validateChallengeAndConsumeAttempt(1L, OtpPurpose.REGISTRATION, "123456"));
    }

    private OtpChallenge buildChallenge(String plainOtp, Instant createdAt) {
        OtpChallenge challenge = new OtpChallenge();
        challenge.setId(100L);
        challenge.setUserId(1L);
        challenge.setPurpose(OtpPurpose.REGISTRATION);
        challenge.setOtpHmac(OtpUtil.computeHmac(1L, OtpPurpose.REGISTRATION, plainOtp, SECRET));
        challenge.setCreatedAt(createdAt);
        challenge.setExpiresAt(createdAt.plus(OtpUtil.EXPIRY_DURATION));
        challenge.setAttemptCount(0);
        challenge.setInvalidated(false);
        return challenge;
    }

    private static class InMemoryOtpDao extends OtpDao {
        private final OtpChallenge challenge;

        private InMemoryOtpDao(OtpChallenge challenge) {
            this.challenge = challenge;
        }

        @Override
        public Optional<OtpChallenge> findLatestChallenge(long userId, OtpPurpose purpose) {
            return Optional.ofNullable(challenge);
        }

        @Override
        public void recordFailedAttempt(long challengeId, int newAttemptCount, boolean invalidate) {
            challenge.setAttemptCount(newAttemptCount);
            challenge.setInvalidated(invalidate);
        }

        @Override
        public void invalidateChallenge(long challengeId) {
            challenge.setInvalidated(true);
        }
    }
}
