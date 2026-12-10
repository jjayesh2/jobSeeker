package com.jobconnect.service;

import com.jobconnect.config.DataSourceConfig;
import com.jobconnect.dao.UserDao;
import com.jobconnect.exception.DataAccessException;
import com.jobconnect.exception.DuplicateEmailException;
import com.jobconnect.exception.InvalidInputException;
import com.jobconnect.model.AccountStatus;
import com.jobconnect.model.OtpPurpose;
import com.jobconnect.model.Role;
import com.jobconnect.model.User;
import com.jobconnect.util.PasswordUtil;
import com.jobconnect.util.ValidationUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Handles user registration validation, BCrypt hashing, and transactional account creation.
 */
public class RegistrationService {

    private static final Logger LOGGER = Logger.getLogger(RegistrationService.class.getName());

    private final UserDao userDao;
    private final OtpService otpService;

    public RegistrationService() {
        this(new UserDao(), new OtpService());
    }

    public RegistrationService(UserDao userDao, OtpService otpService) {
        this.userDao = userDao;
        this.otpService = otpService;
    }

    /**
     * Registers a new Job Seeker or Recruiter in PENDING status inside a JDBC transaction.
     */
    public User register(String rawFullName,
                         String rawEmail,
                         String password,
                         String confirmPassword,
                         String rawRole) {

        String fullName = ValidationUtil.requireNonBlank(rawFullName, "Full name", 120);
        String email = ValidationUtil.requireValidEmail(rawEmail);
        ValidationUtil.requireStrongPassword(password, confirmPassword);

        Role role = Role.fromRegistrationInput(rawRole);
        if (role == null) {
            throw new InvalidInputException("Please select a valid role: Job Seeker or Recruiter.");
        }

        String passwordHash = PasswordUtil.hashPassword(password);

        User newUser = new User();
        newUser.setFullName(fullName);
        newUser.setEmail(email);
        newUser.setPasswordHash(passwordHash);
        newUser.setRole(role);
        newUser.setStatus(AccountStatus.PENDING);

        try (Connection conn = DataSourceConfig.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            try {
                if (userDao.existsByEmail(conn, email)) {
                    throw new DuplicateEmailException("An account with this email address already exists.");
                }

                long userId = userDao.insertUser(conn, newUser);

                if (role == Role.JOB_SEEKER) {
                    userDao.insertCandidateProfile(conn, userId);
                } else {
                    userDao.insertRecruiterProfile(conn, userId, fullName + " Company");
                }

                otpService.createAndSendOtpInTransaction(conn, newUser, OtpPurpose.REGISTRATION);

                conn.commit();
                LOGGER.log(Level.INFO, "Registered new {0} account (PENDING) with userId={1}",
                        new Object[]{role, userId});
                return newUser;
            } catch (RuntimeException ex) {
                rollbackQuietly(conn);
                throw ex;
            } finally {
                restoreAutoCommitQuietly(conn, originalAutoCommit);
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database transaction error during registration.", ex);
            throw new DataAccessException("Unable to complete registration right now. Please try again.", ex);
        }
    }

    private void rollbackQuietly(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException rollbackEx) {
            LOGGER.log(Level.SEVERE, "Failed to rollback registration transaction.", rollbackEx);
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
