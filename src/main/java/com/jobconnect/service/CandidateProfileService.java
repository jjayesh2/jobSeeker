package com.jobconnect.service;

import com.jobconnect.config.DataSourceConfig;
import com.jobconnect.dao.CandidateProfileDao;
import com.jobconnect.dao.UserDao;
import com.jobconnect.exception.DataAccessException;
import com.jobconnect.exception.InvalidInputException;
import com.jobconnect.exception.ResourceNotFoundException;
import com.jobconnect.model.CandidateProfile;
import com.jobconnect.util.ValidationUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Manages Job Seeker profile updates, normalized skills, and account deletion requests.
 */
public class CandidateProfileService {

    private static final Logger LOGGER = Logger.getLogger(CandidateProfileService.class.getName());

    private final CandidateProfileDao profileDao;
    private final UserDao userDao;

    public CandidateProfileService() {
        this(new CandidateProfileDao(), new UserDao());
    }

    public CandidateProfileService(CandidateProfileDao profileDao, UserDao userDao) {
        this.profileDao = profileDao;
        this.userDao = userDao;
    }

    public CandidateProfile getProfile(long userId) {
        return profileDao.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate profile not found."));
    }

    public List<String> getSkillSuggestions() {
        return profileDao.findAllSkillSuggestions();
    }

    /**
     * Updates fullName, candidate_profiles, and candidate_skills inside a single JDBC transaction.
     */
    public CandidateProfile updateProfile(long userId,
                                          String rawFullName,
                                          String rawEducation,
                                          String rawExperience,
                                          String rawLocation,
                                          String rawSummary,
                                          String rawSkillsCsv) {

        String fullName = ValidationUtil.requireNonBlank(rawFullName, "Full name", 120);
        String education = cleanOptional(rawEducation, "Education", 255);
        String experience = cleanOptional(rawExperience, "Experience", 255);
        String location = cleanOptional(rawLocation, "Location", 120);
        String summary = cleanOptional(rawSummary, "Profile summary", 3000);
        List<String> skills = parseSkillsCsv(rawSkillsCsv);

        CandidateProfile profile = new CandidateProfile();
        profile.setUserId(userId);
        profile.setFullName(fullName);
        profile.setEducation(education);
        profile.setExperience(experience);
        profile.setLocation(location);
        profile.setSummary(summary);
        profile.setSkills(skills);

        try (Connection conn = DataSourceConfig.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            try {
                profileDao.updateUserFullName(conn, userId, fullName);
                profileDao.upsertProfile(conn, profile);
                profileDao.replaceCandidateSkills(conn, userId, skills);
                conn.commit();

                LOGGER.log(Level.INFO, "Updated candidate profile and {0} skill(s) for userId={1}",
                        new Object[]{skills.size(), userId});
                return getProfile(userId);
            } catch (RuntimeException ex) {
                rollbackQuietly(conn);
                throw ex;
            } finally {
                restoreAutoCommitQuietly(conn, originalAutoCommit);
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database transaction error updating candidate profile.", ex);
            throw new DataAccessException("Unable to update your profile right now.", ex);
        }
    }

    public void requestAccountDeletion(long userId) {
        userDao.requestAccountDeletion(userId, Instant.now());
        LOGGER.log(Level.INFO, "Account deletion requested by userId={0}", userId);
    }

    public static List<String> parseSkillsCsv(String rawSkillsCsv) {
        if (rawSkillsCsv == null || rawSkillsCsv.isBlank()) {
            return List.of();
        }
        Map<String, String> uniqueByLower = new LinkedHashMap<>();
        String[] parts = rawSkillsCsv.split(",");
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.length() > 80) {
                throw new InvalidInputException("Each skill name must be 80 characters or fewer.");
            }
            uniqueByLower.putIfAbsent(trimmed.toLowerCase(), trimmed);
            if (uniqueByLower.size() > 25) {
                throw new InvalidInputException("You can add up to 25 skills on your profile.");
            }
        }
        return new ArrayList<>(uniqueByLower.values());
    }

    private String cleanOptional(String value, String label, int maxLen) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLen) {
            throw new InvalidInputException(label + " must not exceed " + maxLen + " characters.");
        }
        return trimmed;
    }

    private void rollbackQuietly(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed to rollback profile update transaction.", ex);
        }
    }

    private void restoreAutoCommitQuietly(Connection conn, boolean originalAutoCommit) {
        try {
            conn.setAutoCommit(originalAutoCommit);
        } catch (SQLException ex) {
            LOGGER.log(Level.WARNING, "Failed to restore autoCommit.", ex);
        }
    }
}
