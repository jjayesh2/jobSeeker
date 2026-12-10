package com.jobconnect.dao;

import com.jobconnect.config.DataSourceConfig;
import com.jobconnect.exception.DataAccessException;
import com.jobconnect.model.RecruiterProfile;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Data Access Object for recruiter_profiles (company details).
 */
public class RecruiterProfileDao {

    private static final Logger LOGGER = Logger.getLogger(RecruiterProfileDao.class.getName());

    private static final String SQL_FIND_BY_USER_ID =
            "SELECT u.id AS user_id, u.full_name, u.email, "
            + "rp.company_name, rp.company_website, rp.company_location, rp.company_description, rp.updated_at "
            + "FROM users u "
            + "LEFT JOIN recruiter_profiles rp ON u.id = rp.user_id "
            + "WHERE u.id = ? LIMIT 1";

    private static final String SQL_UPDATE_USER_NAME =
            "UPDATE users SET full_name = ? WHERE id = ?";

    private static final String SQL_UPSERT_COMPANY =
            "INSERT INTO recruiter_profiles "
            + "(user_id, company_name, company_website, company_location, company_description) "
            + "VALUES (?, ?, ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE "
            + "company_name = VALUES(company_name), "
            + "company_website = VALUES(company_website), "
            + "company_location = VALUES(company_location), "
            + "company_description = VALUES(company_description)";

    public Optional<RecruiterProfile> findByUserId(long userId) {
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_USER_ID)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    RecruiterProfile profile = new RecruiterProfile();
                    profile.setUserId(rs.getLong("user_id"));
                    profile.setFullName(rs.getString("full_name"));
                    profile.setEmail(rs.getString("email"));
                    profile.setCompanyName(rs.getString("company_name"));
                    profile.setCompanyWebsite(rs.getString("company_website"));
                    profile.setCompanyLocation(rs.getString("company_location"));
                    profile.setCompanyDescription(rs.getString("company_description"));
                    Timestamp updatedTs = rs.getTimestamp("updated_at");
                    if (updatedTs != null) {
                        profile.setUpdatedAt(updatedTs.toInstant());
                    }
                    return Optional.of(profile);
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed loading recruiter company profile.", ex);
            throw new DataAccessException("Unable to load company profile right now.", ex);
        }
    }

    public void updateRecruiterFullName(Connection conn, long userId, String fullName) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_USER_NAME)) {
            ps.setString(1, fullName);
            ps.setLong(2, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed updating recruiter name.", ex);
            throw new DataAccessException("Unable to update profile right now.", ex);
        }
    }

    public void upsertCompanyProfile(Connection conn, RecruiterProfile profile) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_UPSERT_COMPANY)) {
            ps.setLong(1, profile.getUserId());
            ps.setString(2, profile.getCompanyName());
            ps.setString(3, profile.getCompanyWebsite());
            ps.setString(4, profile.getCompanyLocation());
            ps.setString(5, profile.getCompanyDescription());
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed saving recruiter company profile.", ex);
            throw new DataAccessException("Unable to save company profile right now.", ex);
        }
    }
}
