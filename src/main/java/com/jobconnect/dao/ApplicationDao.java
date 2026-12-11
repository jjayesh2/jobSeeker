package com.jobconnect.dao;

import com.jobconnect.config.DataSourceConfig;
import com.jobconnect.exception.DataAccessException;
import com.jobconnect.exception.InvalidInputException;
import com.jobconnect.model.ApplicantView;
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

    private static final String SQL_FIND_APPLICANTS_BASE =
            "SELECT a.id AS application_id, a.job_id, a.candidate_id, a.resume_file_id, "
            + "a.cover_note, a.status, a.applied_at, "
            + "j.title AS job_title, "
            + "u.full_name AS candidate_name, u.email AS candidate_email, "
            + "cp.location AS candidate_location, cp.education AS candidate_education, "
            + "cp.experience AS candidate_experience, "
            + "rf.original_filename AS resume_filename "
            + "FROM applications a "
            + "INNER JOIN jobs j ON a.job_id = j.id "
            + "INNER JOIN users u ON a.candidate_id = u.id "
            + "LEFT JOIN candidate_profiles cp ON u.id = cp.user_id "
            + "LEFT JOIN resume_files rf ON a.resume_file_id = rf.id "
            + "WHERE j.recruiter_id = ? ";

    private static final String SQL_FIND_CANDIDATE_SKILLS =
            "SELECT s.name FROM candidate_skills cs "
            + "INNER JOIN skills s ON cs.skill_id = s.id "
            + "WHERE cs.candidate_id = ? ORDER BY s.name ASC";

    private static final String SQL_FIND_OWNERSHIP =
            "SELECT a.id AS application_id, a.job_id, j.recruiter_id, a.status "
            + "FROM applications a "
            + "INNER JOIN jobs j ON a.job_id = j.id "
            + "WHERE a.id = ? LIMIT 1";

    private static final String SQL_UPDATE_STATUS =
            "UPDATE applications SET status = ? WHERE id = ?";

    private static final String SQL_COUNT_BY_STATUS_RECRUITER =
            "SELECT a.status, COUNT(*) AS cnt "
            + "FROM applications a "
            + "INNER JOIN jobs j ON a.job_id = j.id "
            + "WHERE j.recruiter_id = ? "
            + "GROUP BY a.status";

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

    public List<ApplicantView> findApplicantsForRecruiter(long recruiterId,
                                                          Long jobIdFilter,
                                                          ApplicationStatus statusFilter) {
        StringBuilder sql = new StringBuilder(SQL_FIND_APPLICANTS_BASE);
        if (jobIdFilter != null) {
            sql.append("AND a.job_id = ? ");
        }
        if (statusFilter != null) {
            sql.append("AND a.status = ? ");
        }
        sql.append("ORDER BY a.applied_at DESC, a.id DESC");

        List<ApplicantView> applicants = new ArrayList<>();
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            int idx = 1;
            ps.setLong(idx++, recruiterId);
            if (jobIdFilter != null) {
                ps.setLong(idx++, jobIdFilter);
            }
            if (statusFilter != null) {
                ps.setString(idx, statusFilter.name());
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ApplicantView view = new ApplicantView();
                    view.setApplicationId(rs.getLong("application_id"));
                    view.setJobId(rs.getLong("job_id"));
                    view.setJobTitle(rs.getString("job_title"));
                    view.setCandidateId(rs.getLong("candidate_id"));
                    view.setCandidateName(rs.getString("candidate_name"));
                    view.setCandidateEmail(rs.getString("candidate_email"));
                    view.setCandidateLocation(rs.getString("candidate_location"));
                    view.setCandidateEducation(rs.getString("candidate_education"));
                    view.setCandidateExperience(rs.getString("candidate_experience"));

                    long resumeId = rs.getLong("resume_file_id");
                    if (!rs.wasNull()) {
                        view.setResumeFileId(resumeId);
                    }
                    view.setResumeOriginalFilename(rs.getString("resume_filename"));
                    view.setCoverNote(rs.getString("cover_note"));
                    view.setStatus(ApplicationStatus.valueOf(rs.getString("status")));
                    Timestamp appliedTs = rs.getTimestamp("applied_at");
                    if (appliedTs != null) {
                        view.setAppliedAt(appliedTs.toInstant());
                    }
                    applicants.add(view);
                }
            }

            try (PreparedStatement skillPs = conn.prepareStatement(SQL_FIND_CANDIDATE_SKILLS)) {
                for (ApplicantView view : applicants) {
                    skillPs.setLong(1, view.getCandidateId());
                    List<String> skills = new ArrayList<>();
                    try (ResultSet skillRs = skillPs.executeQuery()) {
                        while (skillRs.next()) {
                            skills.add(skillRs.getString("name"));
                        }
                    }
                    view.setCandidateSkills(skills);
                }
            }

            return applicants;
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed loading applicants for recruiter.", ex);
            throw new DataAccessException("Unable to load applicants right now.", ex);
        }
    }

    public Optional<ApplicationOwnership> findApplicationOwnership(long applicationId) {
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_OWNERSHIP)) {
            ps.setLong(1, applicationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new ApplicationOwnership(
                            rs.getLong("application_id"),
                            rs.getLong("job_id"),
                            rs.getLong("recruiter_id"),
                            ApplicationStatus.valueOf(rs.getString("status"))
                    ));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed verifying application ownership.", ex);
            throw new DataAccessException("Unable to verify application permissions right now.", ex);
        }
    }

    public void updateStatus(long applicationId, ApplicationStatus newStatus) {
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_UPDATE_STATUS)) {
            ps.setString(1, newStatus.name());
            ps.setLong(2, applicationId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed updating application status.", ex);
            throw new DataAccessException("Unable to update application status right now.", ex);
        }
    }

    public Map<ApplicationStatus, Integer> countByStatusForRecruiter(long recruiterId) {
        Map<ApplicationStatus, Integer> counts = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus status : ApplicationStatus.values()) {
            counts.put(status, 0);
        }
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_COUNT_BY_STATUS_RECRUITER)) {
            ps.setLong(1, recruiterId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ApplicationStatus status = ApplicationStatus.valueOf(rs.getString("status"));
                    counts.put(status, rs.getInt("cnt"));
                }
            }
            return counts;
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed counting recruiter applications by status.", ex);
            throw new DataAccessException("Unable to load applicant statistics right now.", ex);
        }
    }

    public record ApplicationOwnership(long applicationId, long jobId, long recruiterId, ApplicationStatus status) {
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
