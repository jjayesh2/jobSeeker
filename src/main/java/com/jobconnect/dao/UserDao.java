package com.jobconnect.dao;

import com.jobconnect.config.DataSourceConfig;
import com.jobconnect.exception.DataAccessException;
import com.jobconnect.exception.DuplicateEmailException;
import com.jobconnect.model.AccountStatus;
import com.jobconnect.model.Role;
import com.jobconnect.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Data Access Object for the users table and initial role profile creation.
 * Uses PreparedStatement exclusively and wraps SQLException in DataAccessException.
 */
public class UserDao {

    private static final Logger LOGGER = Logger.getLogger(UserDao.class.getName());

    private static final String SQL_EXISTS_BY_EMAIL =
            "SELECT 1 FROM users WHERE email = ? LIMIT 1";

    private static final String SQL_FIND_BY_EMAIL =
            "SELECT id, full_name, email, password_hash, role, status, "
            + "failed_login_attempts, locked_until, created_at "
            + "FROM users WHERE email = ? LIMIT 1";

    private static final String SQL_INSERT_USER =
            "INSERT INTO users (full_name, email, password_hash, role, status) "
            + "VALUES (?, ?, ?, ?, ?)";

    private static final String SQL_INSERT_CANDIDATE_PROFILE =
            "INSERT INTO candidate_profiles (user_id) VALUES (?)";

    private static final String SQL_INSERT_RECRUITER_PROFILE =
            "INSERT INTO recruiter_profiles (user_id, company_name) VALUES (?, ?)";

    private static final String SQL_ACTIVATE_USER =
            "UPDATE users SET status = 'ACTIVE' WHERE id = ?";

    private static final String SQL_FIND_BY_ID =
            "SELECT id, full_name, email, password_hash, role, status, "
            + "failed_login_attempts, locked_until, created_at "
            + "FROM users WHERE id = ? LIMIT 1";

    private static final String SQL_RECORD_FAILED_LOGIN =
            "UPDATE users SET failed_login_attempts = ?, locked_until = ? WHERE id = ?";

    private static final String SQL_RESET_LOGIN_FAILURES =
            "UPDATE users SET failed_login_attempts = 0, locked_until = NULL WHERE id = ?";

    private static final String SQL_REQUEST_DELETION =
            "UPDATE users SET status = 'DELETION_REQUESTED', deletion_requested_at = ? WHERE id = ?";

    /**
     * Checks whether an email address already exists using an active transaction Connection.
     */
    public boolean existsByEmail(Connection conn, String email) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_EXISTS_BY_EMAIL)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed checking email existence.", ex);
            throw new DataAccessException("Unable to verify email availability right now.", ex);
        }
    }

    /**
     * Looks up a user by email using a pooled Connection.
     */
    public Optional<User> findByEmail(String email) {
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_EMAIL)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed finding user by email.", ex);
            throw new DataAccessException("Unable to look up account right now.", ex);
        }
    }

    /**
     * Inserts a new user row inside an ongoing transaction and returns the generated user ID.
     */
    public long insertUser(Connection conn, User user) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT_USER, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getFullName());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getRole().name());
            ps.setString(5, user.getStatus().name());

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DataAccessException("Could not create user account.", new SQLException("No rows inserted"));
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long generatedId = keys.getLong(1);
                    user.setId(generatedId);
                    return generatedId;
                }
                throw new DataAccessException("Could not retrieve new user ID.", new SQLException("Missing generated key"));
            }
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new DuplicateEmailException("An account with this email address already exists.");
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1062) {
                throw new DuplicateEmailException("An account with this email address already exists.");
            }
            LOGGER.log(Level.SEVERE, "Failed inserting user row.", ex);
            throw new DataAccessException("Unable to register account right now.", ex);
        }
    }

    /**
     * Creates an empty candidate_profiles record inside the registration transaction.
     */
    public void insertCandidateProfile(Connection conn, long userId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT_CANDIDATE_PROFILE)) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed creating initial candidate profile.", ex);
            throw new DataAccessException("Unable to initialize job seeker profile.", ex);
        }
    }

    /**
     * Creates an initial recruiter_profiles record inside the registration transaction.
     */
    public void insertRecruiterProfile(Connection conn, long userId, String defaultCompanyName) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT_RECRUITER_PROFILE)) {
            ps.setLong(1, userId);
            ps.setString(2, defaultCompanyName);
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed creating initial recruiter profile.", ex);
            throw new DataAccessException("Unable to initialize recruiter profile.", ex);
        }
    }

    /**
     * Marks a PENDING user account as ACTIVE inside the OTP verification transaction.
     */
    public void activateUser(Connection conn, long userId) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_ACTIVATE_USER)) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed activating user account.", ex);
            throw new DataAccessException("Unable to activate account right now.", ex);
        }
    }

    public Optional<User> findById(long userId) {
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed finding user by ID.", ex);
            throw new DataAccessException("Unable to load account details right now.", ex);
        }
    }

    public void recordFailedLogin(long userId, int failedAttempts, Instant lockedUntil) {
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_RECORD_FAILED_LOGIN)) {
            ps.setInt(1, failedAttempts);
            if (lockedUntil != null) {
                ps.setTimestamp(2, Timestamp.from(lockedUntil));
            } else {
                ps.setNull(2, java.sql.Types.TIMESTAMP);
            }
            ps.setLong(3, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed recording login failure count.", ex);
            throw new DataAccessException("Unable to process login right now.", ex);
        }
    }

    public void resetLoginFailures(long userId) {
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_RESET_LOGIN_FAILURES)) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed resetting login failure count.", ex);
            throw new DataAccessException("Unable to process login right now.", ex);
        }
    }

    public void requestAccountDeletion(long userId, Instant requestedAt) {
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_REQUEST_DELETION)) {
            ps.setTimestamp(1, Timestamp.from(requestedAt));
            ps.setLong(2, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed marking account deletion request.", ex);
            throw new DataAccessException("Unable to process account deletion request right now.", ex);
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setFullName(rs.getString("full_name"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setRole(Role.valueOf(rs.getString("role")));
        user.setStatus(AccountStatus.valueOf(rs.getString("status")));
        user.setFailedLoginAttempts(rs.getInt("failed_login_attempts"));

        Timestamp lockedTs = rs.getTimestamp("locked_until");
        if (lockedTs != null) {
            user.setLockedUntil(lockedTs.toInstant());
        }
        Timestamp createdTs = rs.getTimestamp("created_at");
        if (createdTs != null) {
            user.setCreatedAt(createdTs.toInstant());
        }
        return user;
    }
}
