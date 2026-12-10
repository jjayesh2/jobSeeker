package com.jobconnect.service;

import com.jobconnect.dao.UserDao;
import com.jobconnect.exception.AuthenticationException;
import com.jobconnect.model.AccountStatus;
import com.jobconnect.model.Role;
import com.jobconnect.model.SessionUser;
import com.jobconnect.model.User;
import com.jobconnect.util.PasswordUtil;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-10T12:00:00Z");

    @Test
    void activeUserWithValidPasswordLogsInAndResetsFailures() {
        User user = createActiveUser("Secret123");
        user.setFailedLoginAttempts(2);
        InMemoryUserDao dao = new InMemoryUserDao(user);
        AuthService authService = new AuthService(dao, Clock.fixed(NOW, ZoneOffset.UTC));

        SessionUser sessionUser = authService.authenticate("user@example.com", "Secret123");

        assertEquals(user.getId(), sessionUser.getId());
        assertEquals(Role.JOB_SEEKER, sessionUser.getRole());
        assertEquals(0, user.getFailedLoginAttempts());
        assertNull(user.getLockedUntil());
    }

    @Test
    void fiveFailedLoginsLockAccountTemporarily() {
        User user = createActiveUser("Secret123");
        InMemoryUserDao dao = new InMemoryUserDao(user);
        AuthService authService = new AuthService(dao, Clock.fixed(NOW, ZoneOffset.UTC));

        for (int i = 0; i < 5; i++) {
            assertThrows(AuthenticationException.class,
                    () -> authService.authenticate("user@example.com", "WrongPass1"));
        }

        assertEquals(5, user.getFailedLoginAttempts());
        assertNotNull(user.getLockedUntil());

        // Even the correct password is blocked while locked
        assertThrows(AuthenticationException.class,
                () -> authService.authenticate("user@example.com", "Secret123"));
    }

    @Test
    void pendingAndSuspendedAccountsCannotLogIn() {
        User user = createActiveUser("Secret123");
        user.setStatus(AccountStatus.PENDING);
        AuthService authService = new AuthService(new InMemoryUserDao(user), Clock.fixed(NOW, ZoneOffset.UTC));

        assertThrows(AuthenticationException.class,
                () -> authService.authenticate("user@example.com", "Secret123"));

        user.setStatus(AccountStatus.SUSPENDED);
        assertThrows(AuthenticationException.class,
                () -> authService.authenticate("user@example.com", "Secret123"));
    }

    private User createActiveUser(String plainPassword) {
        User user = new User();
        user.setId(42L);
        user.setFullName("Priya Sharma");
        user.setEmail("user@example.com");
        user.setPasswordHash(PasswordUtil.hashPassword(plainPassword));
        user.setRole(Role.JOB_SEEKER);
        user.setStatus(AccountStatus.ACTIVE);
        return user;
    }

    private static class InMemoryUserDao extends UserDao {
        private final User user;

        private InMemoryUserDao(User user) {
            this.user = user;
        }

        @Override
        public Optional<User> findByEmail(String email) {
            if (user != null && user.getEmail().equals(email)) {
                return Optional.of(user);
            }
            return Optional.empty();
        }

        @Override
        public void recordFailedLogin(long userId, int failedAttempts, Instant lockedUntil) {
            user.setFailedLoginAttempts(failedAttempts);
            user.setLockedUntil(lockedUntil);
        }

        @Override
        public void resetLoginFailures(long userId) {
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
        }
    }
}
