package com.jobconnect.dao;

import com.jobconnect.config.DataSourceConfig;
import com.jobconnect.exception.DataAccessException;
import com.jobconnect.exception.InvalidInputException;
import com.jobconnect.model.Application;
import com.jobconnect.model.ApplicationStatus;
import com.jobconnect.model.EmploymentType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Data Access Object for applications (enforces single application per job + candidate).
 */
public class ApplicationDao {

    private static final Logger LOGGER = Logger.getLogger(ApplicationDao.class.getName());

    private static final String SQL_INSERT =
            "INSERT INTO applications (job_id, candidate_id, resume_file_id, cover_note, status) "
            + "VALUES (?, ?, ?, ?, 'PENDING')";

    private static final String SQL_FIND_BY_JOB_AND_CANDIDATE =
            "SELECT a.id, a.job_id, a.candidate_id, a.resume_file_id, a.cover_note, a.status, "
            + "a.applied_at, a.updated_at, "
            + "j.title AS job_title, j.location AS job_location, j.employment_type, "
            + "rp.company_name, rf.original_filename AS resume_filename "
            + "FROM applications a "
            + "INNER JOIN jobs j ON a.job_id = j.id "
            + "INNER JOIN recruiter_profiles rp ON j.recruiter_id = rp.user_id "
            + "LEFT JOIN resume_files rf ON a.resume_file_id = rf.id "
            + "WHERE a.job_id = ? AND a.candidate_id = ? LIMIT 1";

    private static final String SQL_FIND_BY_CANDIDATE =
            "SELECT a.id, a.job_id, a.candidate_id, a.resume_file_id, a.cover_note, a.status, "
            + "a.applied_at, a.updated_at, "
            + "j.title AS job_title, j.location AS job_location, j.employment_type, "
            + "rp.company_name, rf.original_filename AS resume_filename "
            + "FROM applications a "
            + "INNER JOIN jobs j ON a.job_id = j.id "
            + "INNER JOIN recruiter_profiles rp ON j.recruiter_id = rp.user_id "
            + "LEFT JOIN resume_files rf ON a.resume_file_id = rf.id "
            + "WHERE a.candidate_id = ? "
            + "ORDER BY a.applied_at DESC, a.id DESC";

    private static final String SQL_COUNT_BY_STATUS =
            "SELECT status, COUNT(*) AS cnt FROM applications WHERE candidate_id = ? GROUP BY status";

    public long createApplication(Application app) {
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, app.getJobId());
            ps.setLong(2, app.getCandidateId());
            if (app.getResumeFileId() != null) {
                ps.setLong(3, app.getResumeFileId());
            } else {
                ps.setNull(3, Types.BIGINT);
            }
            ps.setString(4, app.getCoverNote());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    app.setId(id);
                    return id;
                }
                throw new DataAccessException("Failed retrieving application ID.",
                        new SQLException("Missing generated key"));
            }
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new InvalidInputException("You have already applied to this job.");
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1062) {
                throw new InvalidInputException("You have already applied to this job.");
            }
            LOGGER.log(Level.SEVERE, "Failed creating job application.", ex);
            throw new DataAccessException("Unable to submit your application right now.", ex);
        }
    }

    public Optional<Application> findByJobAndCandidate(long jobId, long candidateId) {
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_JOB_AND_CANDIDATE)) {
            ps.setLong(1, jobId);
            ps.setLong(2, candidateId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed checking existing job application.", ex);
            throw new DataAccessException("Unable to check application status right now.", ex);
        }
    }

    public List<Application> findByCandidateId(long candidateId) {
        List<Application> applications = new ArrayList<>();
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_CANDIDATE)) {
            ps.setLong(1, candidateId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    applications.add(mapRow(rs));
                }
            }
            return applications;
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed loading candidate applications.", ex);
            throw new DataAccessException("Unable to load your applications right now.", ex);
        }
    }

    public Map<ApplicationStatus, Integer> countByStatusForCandidate(long candidateId) {
        Map<ApplicationStatus, Integer> counts = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus status : ApplicationStatus.values()) {
            counts.put(status, 0);
        }
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_COUNT_BY_STATUS)) {
            ps.setLong(1, candidateId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ApplicationStatus status = ApplicationStatus.valueOf(rs.getString("status"));
                    counts.put(status, rs.getInt("cnt"));
                }
            }
            return counts;
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed counting candidate applications by status.", ex);
            throw new DataAccessException("Unable to load application statistics right now.", ex);
        }
    }

    private Application mapRow(ResultSet rs) throws SQLException {
        Application app = new Application();
        app.setId(rs.getLong("id"));
        app.setJobId(rs.getLong("job_id"));
        app.setCandidateId(rs.getLong("candidate_id"));

        long resumeId = rs.getLong("resume_file_id");
        if (!rs.wasNull()) {
            app.setResumeFileId(resumeId);
        }
        app.setResumeOriginalFilename(rs.getString("resume_filename"));
        app.setCoverNote(rs.getString("cover_note"));
        app.setStatus(ApplicationStatus.valueOf(rs.getString("status")));
        app.setJobTitle(rs.getString("job_title"));
        app.setJobLocation(rs.getString("job_location"));
        app.setCompanyName(rs.getString("company_name"));
        app.setEmploymentType(EmploymentType.valueOf(rs.getString("employment_type")));

        Timestamp appliedTs = rs.getTimestamp("applied_at");
        if (appliedTs != null) {
            app.setAppliedAt(appliedTs.toInstant());
        }
        Timestamp updatedTs = rs.getTimestamp("updated_at");
        if (updatedTs != null) {
            app.setUpdatedAt(updatedTs.toInstant());
        }
        return app;
    }
}
