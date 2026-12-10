package com.jobconnect.dao;

import com.jobconnect.config.DataSourceConfig;
import com.jobconnect.exception.DataAccessException;
import com.jobconnect.model.CandidateProfile;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Data Access Object for candidate_profiles and normalized many-to-many candidate_skills.
 */
public class CandidateProfileDao {

    private static final Logger LOGGER = Logger.getLogger(CandidateProfileDao.class.getName());

    private static final String SQL_FIND_PROFILE =
            "SELECT u.id AS user_id, u.full_name, u.email, "
            + "cp.education, cp.experience, cp.location, cp.summary, cp.updated_at "
            + "FROM users u "
            + "LEFT JOIN candidate_profiles cp ON u.id = cp.user_id "
            + "WHERE u.id = ? LIMIT 1";

    private static final String SQL_FIND_CANDIDATE_SKILLS =
            "SELECT s.name FROM candidate_skills cs "
            + "INNER JOIN skills s ON cs.skill_id = s.id "
            + "WHERE cs.candidate_id = ? ORDER BY s.name ASC";

    private static final String SQL_UPSERT_PROFILE =
            "INSERT INTO candidate_profiles (user_id, education, experience, location, summary) "
            + "VALUES (?, ?, ?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE "
            + "education = VALUES(education), "
            + "experience = VALUES(experience), "
            + "location = VALUES(location), "
            + "summary = VALUES(summary)";

    private static final String SQL_UPDATE_USER_FULLNAME =
            "UPDATE users SET full_name = ? WHERE id = ?";

    private static final String SQL_DELETE_CANDIDATE_SKILLS =
            "DELETE FROM candidate_skills WHERE candidate_id = ?";

    private static final String SQL_INSERT_SKILL_IGNORE =
            "INSERT IGNORE INTO skills (name) VALUES (?)";

    private static final String SQL_FIND_SKILL_ID =
            "SELECT id FROM skills WHERE name = ? LIMIT 1";

    private static final String SQL_INSERT_CANDIDATE_SKILL =
            "INSERT IGNORE INTO candidate_skills (candidate_id, skill_id) VALUES (?, ?)";

    private static final String SQL_ALL_SKILLS =
            "SELECT name FROM skills ORDER BY name ASC";

    public Optional<CandidateProfile> findByUserId(long userId) {
        try (Connection conn = DataSourceConfig.getConnection()) {
            CandidateProfile profile = null;

            try (PreparedStatement ps = conn.prepareStatement(SQL_FIND_PROFILE)) {
                ps.setLong(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        profile = new CandidateProfile();
                        profile.setUserId(rs.getLong("user_id"));
                        profile.setFullName(rs.getString("full_name"));
                        profile.setEmail(rs.getString("email"));
                        profile.setEducation(rs.getString("education"));
                        profile.setExperience(rs.getString("experience"));
                        profile.setLocation(rs.getString("location"));
                        profile.setSummary(rs.getString("summary"));
                        Timestamp updatedTs = rs.getTimestamp("updated_at");
                        if (updatedTs != null) {
                            profile.setUpdatedAt(updatedTs.toInstant());
                        }
                    }
                }
            }

            if (profile == null) {
                return Optional.empty();
            }

            List<String> skills = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(SQL_FIND_CANDIDATE_SKILLS)) {
                ps.setLong(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        skills.add(rs.getString("name"));
                    }
                }
            }
            profile.setSkills(skills);
            return Optional.of(profile);
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed loading candidate profile.", ex);
            throw new DataAccessException("Unable to load your profile right now.", ex);
        }
    }

    public void updateUserFullName(Connection conn, long userId, String fullName) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_USER_FULLNAME)) {
            ps.setString(1, fullName);
            ps.setLong(2, userId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed updating candidate full name.", ex);
            throw new DataAccessException("Unable to update profile right now.", ex);
        }
    }

    public void upsertProfile(Connection conn, CandidateProfile profile) {
        try (PreparedStatement ps = conn.prepareStatement(SQL_UPSERT_PROFILE)) {
            ps.setLong(1, profile.getUserId());
            ps.setString(2, profile.getEducation());
            ps.setString(3, profile.getExperience());
            ps.setString(4, profile.getLocation());
            ps.setString(5, profile.getSummary());
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed saving candidate profile.", ex);
            throw new DataAccessException("Unable to save profile details right now.", ex);
        }
    }

    public void replaceCandidateSkills(Connection conn, long candidateId, List<String> skillNames) {
        try {
            try (PreparedStatement delStmt = conn.prepareStatement(SQL_DELETE_CANDIDATE_SKILLS)) {
                delStmt.setLong(1, candidateId);
                delStmt.executeUpdate();
            }

            if (skillNames == null || skillNames.isEmpty()) {
                return;
            }

            try (PreparedStatement insertSkillStmt = conn.prepareStatement(SQL_INSERT_SKILL_IGNORE);
                 PreparedStatement findSkillStmt = conn.prepareStatement(SQL_FIND_SKILL_ID);
                 PreparedStatement linkStmt = conn.prepareStatement(SQL_INSERT_CANDIDATE_SKILL)) {

                for (String skillName : skillNames) {
                    insertSkillStmt.setString(1, skillName);
                    insertSkillStmt.executeUpdate();

                    findSkillStmt.setString(1, skillName);
                    try (ResultSet rs = findSkillStmt.executeQuery()) {
                        if (rs.next()) {
                            long skillId = rs.getLong("id");
                            linkStmt.setLong(1, candidateId);
                            linkStmt.setLong(2, skillId);
                            linkStmt.executeUpdate();
                        }
                    }
                }
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed updating candidate skills.", ex);
            throw new DataAccessException("Unable to save your skills right now.", ex);
        }
    }

    public List<String> findAllSkillSuggestions() {
        List<String> skills = new ArrayList<>();
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_ALL_SKILLS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                skills.add(rs.getString("name"));
            }
            return skills;
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed loading skill suggestions.", ex);
            throw new DataAccessException("Unable to load skills list right now.", ex);
        }
    }
}
