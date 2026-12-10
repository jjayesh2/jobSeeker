package com.jobconnect.service;

import com.jobconnect.dao.UserDao;
import com.jobconnect.exception.AuthenticationException;
import com.jobconnect.exception.InvalidInputException;
import com.jobconnect.model.AccountStatus;
import com.jobconnect.model.SessionUser;
import com.jobconnect.model.User;
import com.jobconnect.util.PasswordUtil;
import com.jobconnect.util.ValidationUtil;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Handles email + password authentication, BCrypt verification,
 * account status checks, and temporary login rate-limit lockouts.
 */
public class AuthService {

    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final Duration LOCK_DURATION = Duration.ofMinutes(5);

    private static final Logger LOGGER = Logger.getLogger(AuthService.class.getName());

    private final UserDao userDao;
    private final Clock clock;

    public AuthService() {
        this(new UserDao(), Clock.systemUTC());
    }

    public AuthService(UserDao userDao, Clock clock) {
        this.userDao = userDao;
        this.clock = clock;
    }

    /**
     * Authenticates a user and returns a safe SessionUser (without passwordHash).
     */
    public SessionUser authenticate(String rawEmail, String rawPassword) {
        String email = ValidationUtil.requireValidEmail(rawEmail);
        if (rawPassword == null || rawPassword.isEmpty()) {
            throw new InvalidInputException("Password is required.");
        }

        User user = userDao.findByEmail(email)
                .orElseThrow(() -> new AuthenticationException("Invalid email or password."));

        Instant now = clock.instant();

        // Check active rate-limit lockout before spending CPU on BCrypt
        if (user.getLockedUntil() != null && now.isBefore(user.getLockedUntil())) {
            long secondsLeft = Math.max(1, (Duration.between(now, user.getLockedUntil()).toMillis() + 999) / 1000);
            throw new AuthenticationException(
                    "Too many failed login attempts. Please try again in " + formatWaitTime(secondsLeft) + "."
            );
        }

        boolean passwordValid = PasswordUtil.verifyPassword(rawPassword, user.getPasswordHash());
        if (!passwordValid) {
            int baseAttempts = (user.getLockedUntil() != null && !now.isBefore(user.getLockedUntil()))
                    ? 0
                    : user.getFailedLoginAttempts();
            int nextAttempts = baseAttempts + 1;

            if (nextAttempts >= MAX_FAILED_ATTEMPTS) {
                Instant lockUntil = now.plus(LOCK_DURATION);
                userDao.recordFailedLogin(user.getId(), nextAttempts, lockUntil);
                LOGGER.log(Level.WARNING, "Locked login temporarily for userId={0} after {1} failed attempts.",
                        new Object[]{user.getId(), nextAttempts});
                throw new AuthenticationException(
                        "Too many failed login attempts. Your login is temporarily locked for 5 minutes."
                );
            }

            userDao.recordFailedLogin(user.getId(), nextAttempts, null);
            throw new AuthenticationException("Invalid email or password.");
        }

        // Enforce account status rules
        if (user.getStatus() == AccountStatus.PENDING) {
            throw new AuthenticationException(
                    "Your email is not verified yet. Please verify your account using the OTP sent to your email."
            );
        }
        if (user.getStatus() == AccountStatus.SUSPENDED) {
            throw new AuthenticationException(
                    "Your account has been suspended. Please contact an administrator."
            );
        }
        if (user.getStatus() == AccountStatus.DELETION_REQUESTED) {
            throw new AuthenticationException(
                    "Your account is pending deletion and cannot log in."
            );
        }

        if (user.getFailedLoginAttempts() > 0 || user.getLockedUntil() != null) {
            userDao.resetLoginFailures(user.getId());
        }

        LOGGER.log(Level.INFO, "User logged in: userId={0}, role={1}", new Object[]{user.getId(), user.getRole()});
        return new SessionUser(user.getId(), user.getFullName(), user.getEmail(), user.getRole());
    }

    private String formatWaitTime(long secondsLeft) {
        if (secondsLeft < 60) {
            return secondsLeft + " second(s)";
        }
        long minutes = (secondsLeft + 59) / 60;
        return minutes + " minute(s)";
    }
}
