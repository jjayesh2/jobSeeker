package com.jobconnect.service;

import com.jobconnect.config.DataSourceConfig;
import com.jobconnect.config.EnvConfig;
import com.jobconnect.dao.OtpDao;
import com.jobconnect.dao.UserDao;
import com.jobconnect.exception.AuthenticationException;
import com.jobconnect.exception.DataAccessException;
import com.jobconnect.exception.InvalidInputException;
import com.jobconnect.exception.OtpAttemptsExceededException;
import com.jobconnect.exception.OtpExpiredException;
import com.jobconnect.exception.ResourceNotFoundException;
import com.jobconnect.model.AccountStatus;
import com.jobconnect.model.OtpChallenge;
import com.jobconnect.model.OtpPurpose;
import com.jobconnect.model.User;
import com.jobconnect.util.OtpUtil;
import com.jobconnect.util.ValidationUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Manages OTP challenge creation, 60-second resend cooldown, 5-minute expiry,
 * 5-attempt limits, HMAC-SHA256 verification, and account activation.
 */
public class OtpService {

    private static final Logger LOGGER = Logger.getLogger(OtpService.class.getName());
    private static final Pattern SIX_DIGITS = Pattern.compile("^\\d{6}$");

    private final UserDao userDao;
    private final OtpDao otpDao;
    private final EmailService emailService;
    private final Clock clock;
    private final Supplier<String> secretKeySupplier;

    public OtpService() {
        this(
                new UserDao(),
                new OtpDao(),
                new EmailService(),
                Clock.systemUTC(),
                () -> EnvConfig.getRequired(EnvConfig.OTP_SECRET_KEY)
        );
    }

    public OtpService(UserDao userDao,
                      OtpDao otpDao,
                      EmailService emailService,
                      Clock clock,
                      Supplier<String> secretKeySupplier) {
        this.userDao = userDao;
        this.otpDao = otpDao;
        this.emailService = emailService;
        this.clock = clock;
        this.secretKeySupplier = secretKeySupplier;
    }

    /**
     * Creates a new HMAC-hashed 6-digit OTP inside an open transaction, invalidating
     * any previous active OTPs for the same user & purpose, and sends it via Gmail SMTP.
     */
    public void createAndSendOtpInTransaction(Connection conn, User user, OtpPurpose purpose) {
        Instant now = clock.instant();
        String secretKey = loadOtpSecret();

        otpDao.invalidateActiveChallenges(conn, user.getId(), purpose);

        String plainOtp = OtpUtil.generateSixDigitOtp();
        String otpHmac = OtpUtil.computeHmac(user.getId(), purpose, plainOtp, secretKey);

        OtpChallenge challenge = new OtpChallenge();
        challenge.setUserId(user.getId());
        challenge.setPurpose(purpose);
        challenge.setOtpHmac(otpHmac);
        challenge.setCreatedAt(now);
        challenge.setExpiresAt(now.plus(OtpUtil.EXPIRY_DURATION));

        otpDao.insertChallenge(conn, challenge);
        emailService.sendOtpEmail(user.getEmail(), user.getFullName(), plainOtp, purpose);
    }

    /**
     * Resends a fresh registration OTP if the 60-second cooldown has passed.
     */
    public void resendRegistrationOtp(String rawEmail) {
        String email = ValidationUtil.requireValidEmail(rawEmail);
        User user = userDao.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("No account found for that email address."));

        if (user.getStatus() == AccountStatus.ACTIVE) {
            throw new InvalidInputException("This account is already verified and active.");
        }
        if (user.getStatus() == AccountStatus.SUSPENDED) {
            throw new AuthenticationException("This account has been suspended.");
        }

        Instant now = clock.instant();
        Optional<OtpChallenge> latestOpt = otpDao.findLatestChallenge(user.getId(), OtpPurpose.REGISTRATION);
        if (latestOpt.isPresent()) {
            long waitSeconds = OtpUtil.getRemainingCooldownSeconds(latestOpt.get(), now);
            if (waitSeconds > 0) {
                throw new OtpAttemptsExceededException(
                        "Please wait " + waitSeconds + " second(s) before requesting a new OTP."
                );
            }
        }

        try (Connection conn = DataSourceConfig.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                createAndSendOtpInTransaction(conn, user, OtpPurpose.REGISTRATION);
                conn.commit();
                LOGGER.log(Level.INFO, "Resent registration OTP for userId={0}", user.getId());
            } catch (RuntimeException ex) {
                rollbackQuietly(conn);
                throw ex;
            } finally {
                restoreAutoCommitQuietly(conn, originalAutoCommit);
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database error while resending registration OTP.", ex);
            throw new DataAccessException("Unable to resend verification code right now.", ex);
        }
    }

    /**
     * Verifies a registration OTP and activates the user account inside a transaction.
     */
    public User verifyRegistrationOtp(String rawEmail, String rawOtp) {
        String email = ValidationUtil.requireValidEmail(rawEmail);
        String otp = requireSixDigitOtp(rawOtp);

        User user = userDao.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("No account found for that email address."));

        if (user.getStatus() == AccountStatus.ACTIVE) {
            throw new InvalidInputException("This account is already verified.");
        }
        if (user.getStatus() == AccountStatus.SUSPENDED) {
            throw new AuthenticationException("This account has been suspended.");
        }

        OtpChallenge challenge = validateChallengeAndConsumeAttempt(user.getId(), OtpPurpose.REGISTRATION, otp);

        Instant now = clock.instant();
        try (Connection conn = DataSourceConfig.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                otpDao.markVerified(conn, challenge.getId(), now);
                userDao.activateUser(conn, user.getId());
                conn.commit();

                user.setStatus(AccountStatus.ACTIVE);
                LOGGER.log(Level.INFO, "Activated account via email OTP for userId={0}", user.getId());
                return user;
            } catch (RuntimeException ex) {
                rollbackQuietly(conn);
                throw ex;
            } finally {
                restoreAutoCommitQuietly(conn, originalAutoCommit);
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database error activating user after OTP verification.", ex);
            throw new DataAccessException("Unable to verify your account right now.", ex);
        }
    }

    /**
     * Evaluates OTP validity, expiry (5 min), attempt limits (max 5), and HMAC equality.
     * Increments attempt_count on mismatch; returns the valid OtpChallenge on match.
     */
    public OtpChallenge validateChallengeAndConsumeAttempt(long userId, OtpPurpose purpose, String sixDigitOtp) {
        Instant now = clock.instant();
        String secretKey = loadOtpSecret();

        OtpChallenge challenge = otpDao.findLatestChallenge(userId, purpose)
                .orElseThrow(() -> new OtpExpiredException(
                        "No active verification code found. Please request a new OTP."
                ));

        if (challenge.isInvalidated() || challenge.getVerifiedAt() != null) {
            if (OtpUtil.hasExceededMaxAttempts(challenge)) {
                throw new OtpAttemptsExceededException(
                        "Maximum wrong OTP attempts (5) exceeded. Please request a new OTP."
                );
            }
            throw new OtpExpiredException(
                    "This verification code is no longer valid. Please request a new OTP."
            );
        }

        if (OtpUtil.hasExceededMaxAttempts(challenge)) {
            otpDao.invalidateChallenge(challenge.getId());
            throw new OtpAttemptsExceededException(
                    "Maximum wrong OTP attempts (5) exceeded. Please request a new OTP."
            );
        }

        if (OtpUtil.isExpired(challenge, now)) {
            otpDao.invalidateChallenge(challenge.getId());
            throw new OtpExpiredException(
                    "Your verification code has expired (5-minute limit). Please request a new OTP."
            );
        }

        boolean matches = OtpUtil.matchesHmac(userId, purpose, sixDigitOtp, challenge.getOtpHmac(), secretKey);
        if (!matches) {
            int updatedAttempts = challenge.getAttemptCount() + 1;
            boolean invalidateNow = updatedAttempts >= OtpUtil.MAX_WRONG_ATTEMPTS;
            otpDao.recordFailedAttempt(challenge.getId(), updatedAttempts, invalidateNow);

            if (invalidateNow) {
                throw new OtpAttemptsExceededException(
                        "Maximum wrong OTP attempts (5) exceeded. Please request a new OTP."
                );
            }
            int remaining = OtpUtil.MAX_WRONG_ATTEMPTS - updatedAttempts;
            throw new InvalidInputException(
                    "Incorrect OTP code. You have " + remaining + " attempt(s) remaining."
            );
        }

        return challenge;
    }

    public static String requireSixDigitOtp(String rawOtp) {
        if (rawOtp == null || !SIX_DIGITS.matcher(rawOtp.trim()).matches()) {
            throw new InvalidInputException("Please enter a valid 6-digit numeric OTP code.");
        }
        return rawOtp.trim();
    }

    private String loadOtpSecret() {
        try {
            return secretKeySupplier.get();
        } catch (IllegalStateException ex) {
            LOGGER.log(Level.SEVERE, "JOBCONNECT_OTP_SECRET environment variable is not configured.");
            throw new DataAccessException("OTP security configuration is missing on the server.", ex);
        }
    }

    private void rollbackQuietly(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException rollbackEx) {
            LOGGER.log(Level.SEVERE, "Failed to rollback OTP transaction.", rollbackEx);
        }
    }

    private void restoreAutoCommitQuietly(Connection conn, boolean originalAutoCommit) {
        try {
            conn.setAutoCommit(originalAutoCommit);
        } catch (SQLException ex) {
            LOGGER.log(Level.WARNING, "Failed to restore connection autoCommit flag.", ex);
        }
    }
}
