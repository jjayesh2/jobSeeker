package com.jobconnect.dao;

import com.jobconnect.config.DataSourceConfig;
import com.jobconnect.exception.DataAccessException;
import com.jobconnect.model.ResumeFile;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Data Access Object for resume_files metadata (actual PDF files live outside webapp).
 */
public class ResumeDao {

    private static final Logger LOGGER = Logger.getLogger(ResumeDao.class.getName());

    private static final String SQL_INSERT =
            "INSERT INTO resume_files (candidate_id, original_filename, stored_filename, file_size_bytes, mime_type) "
            + "VALUES (?, ?, ?, ?, ?)";

    private static final String SQL_FIND_BY_CANDIDATE =
            "SELECT id, candidate_id, original_filename, stored_filename, file_size_bytes, mime_type, uploaded_at "
            + "FROM resume_files WHERE candidate_id = ? ORDER BY uploaded_at DESC, id DESC";

    private static final String SQL_FIND_BY_ID =
            "SELECT id, candidate_id, original_filename, stored_filename, file_size_bytes, mime_type, uploaded_at "
            + "FROM resume_files WHERE id = ? LIMIT 1";

    private static final String SQL_SHARED_WITH_RECRUITER =
            "SELECT 1 FROM applications a "
            + "INNER JOIN jobs j ON a.job_id = j.id "
            + "WHERE a.resume_file_id = ? AND j.recruiter_id = ? LIMIT 1";

    public long insert(ResumeFile resume) {
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, resume.getCandidateId());
            ps.setString(2, resume.getOriginalFilename());
            ps.setString(3, resume.getStoredFilename());
            ps.setInt(4, resume.getFileSizeBytes());
            ps.setString(5, resume.getMimeType());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    resume.setId(id);
                    return id;
                }
                throw new DataAccessException("Failed retrieving uploaded resume ID.",
                        new SQLException("Missing generated key"));
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed saving resume metadata.", ex);
            throw new DataAccessException("Unable to save resume record right now.", ex);
        }
    }

    public List<ResumeFile> findByCandidateId(long candidateId) {
        List<ResumeFile> results = new ArrayList<>();
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_CANDIDATE)) {
            ps.setLong(1, candidateId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
            return results;
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed listing candidate resumes.", ex);
            throw new DataAccessException("Unable to load your resumes right now.", ex);
        }
    }

    public Optional<ResumeFile> findById(long resumeId) {
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_BY_ID)) {
            ps.setLong(1, resumeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed finding resume by ID.", ex);
            throw new DataAccessException("Unable to retrieve resume right now.", ex);
        }
    }

    public boolean isSharedWithRecruiter(long resumeId, long recruiterId) {
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_SHARED_WITH_RECRUITER)) {
            ps.setLong(1, resumeId);
            ps.setLong(2, recruiterId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed verifying resume ownership for recruiter.", ex);
            throw new DataAccessException("Unable to verify resume permissions right now.", ex);
        }
    }

    private ResumeFile mapRow(ResultSet rs) throws SQLException {
        ResumeFile file = new ResumeFile();
        file.setId(rs.getLong("id"));
        file.setCandidateId(rs.getLong("candidate_id"));
        file.setOriginalFilename(rs.getString("original_filename"));
        file.setStoredFilename(rs.getString("stored_filename"));
        file.setFileSizeBytes(rs.getInt("file_size_bytes"));
        file.setMimeType(rs.getString("mime_type"));
        Timestamp uploadedTs = rs.getTimestamp("uploaded_at");
        if (uploadedTs != null) {
            file.setUploadedAt(uploadedTs.toInstant());
        }
        return file;
    }
}
