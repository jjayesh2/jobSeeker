package com.jobconnect.dao;

import com.jobconnect.config.DataSourceConfig;
import com.jobconnect.exception.DataAccessException;
import com.jobconnect.model.OtpChallenge;
import com.jobconnect.model.OtpPurpose;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Data Access Object for otp_challenges.
 * Stores and queries HMAC hashes only; never stores or logs plain OTP codes.
 */
public class OtpDao {

    private static final Logger LOGGER = Logger.getLogger(OtpDao.class.getName());

    private static final String SQL_INVALIDATE_OLD =
            "UPDATE otp_challenges SET is_invalidated = TRUE "
            + "WHERE user_id = ? AND purpose = ? AND is_invalidated = FALSE";

    private static final String SQL_INSERT =
            "INSERT INTO otp_challenges (user_id, purpose, otp_hmac, expires_at, created_at) "
            + "VALUES (?, ?, ?, ?, ?)";

    private static final String SQL_FIND_LATEST =
            "SELECT id, user_id, purpose, otp_hmac, expires_at, attempt_count, "
            + "is_invalidated, verified_at, created_at "
            + "FROM otp_challenges WHERE user_id = ? AND purpose = ? "
            + "ORDER BY created_at DESC, id DESC LIMIT 1";

    private static final String SQL_RECORD_FAILED_ATTEMPT =
            "UPDATE otp_challenges SET attempt_count = ?, is_invalidated = ? WHERE id = ?";

    private static final String SQL_INVALIDATE_ONE =
            "UPDATE otp_challenges SET is_invalidated = TRUE WHERE id = ?";

    private static final String SQL_MARK_VERIFIED =
            "UPDATE otp_challenges SET verified_at = ?, is_invalidated = TRUE WHERE id = ?";

    public void invalidateActiveChallenges(Connection conn, long userId, OtpPurpose purpose) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INVALIDATE_OLD)) {
            ps.setLong(1, userId);
            ps.setString(2, purpose.name());
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed invalidating previous OTP challenges.", ex);
            throw new DataAccessException("Unable to prepare verification code right now.", ex);
        }
    }

    public long insertChallenge(Connection conn, OtpChallenge challenge) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, challenge.getUserId());
            ps.setString(2, challenge.getPurpose().name());
            ps.setString(3, challenge.getOtpHmac());
            ps.setTimestamp(4, Timestamp.from(challenge.getExpiresAt()));
            ps.setTimestamp(5, Timestamp.from(challenge.getCreatedAt()));

            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    challenge.setId(id);
                    return id;
                }
                throw new DataAccessException("Could not retrieve OTP challenge ID.",
                        new SQLException("Missing generated key"));
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed inserting OTP challenge.", ex);
            throw new DataAccessException("Unable to create verification code right now.", ex);
        }
    }

    public Optional<OtpChallenge> findLatestChallenge(long userId, OtpPurpose purpose) {
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_LATEST)) {
            ps.setLong(1, userId);
            ps.setString(2, purpose.name());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed loading latest OTP challenge.", ex);
            throw new DataAccessException("Unable to check verification code right now.", ex);
        }
    }

    public void recordFailedAttempt(long challengeId, int newAttemptCount, boolean invalidate) {
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_RECORD_FAILED_ATTEMPT)) {
            ps.setInt(1, newAttemptCount);
            ps.setBoolean(2, invalidate);
            ps.setLong(3, challengeId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed updating OTP attempt count.", ex);
            throw new DataAccessException("Unable to verify OTP right now.", ex);
        }
    }

    public void invalidateChallenge(long challengeId) {
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INVALIDATE_ONE)) {
            ps.setLong(1, challengeId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed invalidating expired OTP challenge.", ex);
            throw new DataAccessException("Unable to verify OTP right now.", ex);
        }
    }

    public void markVerified(Connection conn, long challengeId, Instant verifiedAt) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_MARK_VERIFIED)) {
            ps.setTimestamp(1, Timestamp.from(verifiedAt));
            ps.setLong(2, challengeId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed marking OTP challenge as verified.", ex);
            throw new DataAccessException("Unable to complete OTP verification right now.", ex);
        }
    }

    private OtpChallenge mapRow(ResultSet rs) throws SQLException {
        OtpChallenge challenge = new OtpChallenge();
        challenge.setId(rs.getLong("id"));
        challenge.setUserId(rs.getLong("user_id"));
        challenge.setPurpose(OtpPurpose.valueOf(rs.getString("purpose")));
        challenge.setOtpHmac(rs.getString("otp_hmac"));

        Timestamp expiresTs = rs.getTimestamp("expires_at");
        if (expiresTs != null) {
            challenge.setExpiresAt(expiresTs.toInstant());
        }
        challenge.setAttemptCount(rs.getInt("attempt_count"));
        challenge.setInvalidated(rs.getBoolean("is_invalidated"));

        Timestamp verifiedTs = rs.getTimestamp("verified_at");
        if (verifiedTs != null) {
            challenge.setVerifiedAt(verifiedTs.toInstant());
        }
        Timestamp createdTs = rs.getTimestamp("created_at");
        if (createdTs != null) {
            challenge.setCreatedAt(createdTs.toInstant());
        }
        return challenge;
    }
}
