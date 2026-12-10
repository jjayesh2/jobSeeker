package com.jobconnect.service;

import com.jobconnect.config.EnvConfig;
import com.jobconnect.dao.ResumeDao;
import com.jobconnect.exception.AccessDeniedException;
import com.jobconnect.exception.DataAccessException;
import com.jobconnect.exception.ResourceNotFoundException;
import com.jobconnect.model.ResumeFile;
import com.jobconnect.model.Role;
import com.jobconnect.model.SessionUser;
import com.jobconnect.util.PdfValidationUtil;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Validates, stores, and authorizes PDF resume uploads/downloads outside the webapp directory.
 */
public class ResumeService {

    private static final Logger LOGGER = Logger.getLogger(ResumeService.class.getName());

    private final ResumeDao resumeDao;
    private final Path uploadDirectory;

    public ResumeService() {
        this(new ResumeDao(), resolveDefaultUploadDir());
    }

    public ResumeService(ResumeDao resumeDao, Path uploadDirectory) {
        this.resumeDao = resumeDao;
        this.uploadDirectory = uploadDirectory.toAbsolutePath().normalize();
    }

    public static Path resolveDefaultUploadDir() {
        String fallback = System.getProperty("user.home") + File.separator + "jobconnect_uploads";
        return Paths.get(EnvConfig.getOptional(EnvConfig.UPLOAD_DIR, fallback));
    }

    public List<ResumeFile> listCandidateResumes(long candidateId) {
        return resumeDao.findByCandidateId(candidateId);
    }

    /**
     * Validates PDF bytes (%PDF- header, <= 2 MB), saves with a random UUID filename outside webapp,
     * and stores metadata in MySQL.
     */
    public ResumeFile uploadResume(long candidateId, String submittedFilename, byte[] fileBytes) {
        PdfValidationUtil.validatePdfBytes(fileBytes);

        String safeOriginal = PdfValidationUtil.sanitizeOriginalFilename(submittedFilename);
        String storedFilename = PdfValidationUtil.generateStoredFilename();

        try {
            Files.createDirectories(uploadDirectory);
        } catch (IOException ex) {
            LOGGER.log(Level.SEVERE, "Could not create resume upload directory.", ex);
            throw new DataAccessException("Resume storage directory is unavailable right now.", ex);
        }

        Path targetPath = uploadDirectory.resolve(storedFilename).normalize();
        if (!targetPath.startsWith(uploadDirectory)) {
            throw new AccessDeniedException("Invalid resume storage path.");
        }

        try {
            Files.write(targetPath, fileBytes);
        } catch (IOException ex) {
            LOGGER.log(Level.SEVERE, "Failed writing PDF resume to disk.", ex);
            throw new DataAccessException("Could not save resume file to storage.", ex);
        }

        ResumeFile record = new ResumeFile();
        record.setCandidateId(candidateId);
        record.setOriginalFilename(safeOriginal);
        record.setStoredFilename(storedFilename);
        record.setFileSizeBytes(fileBytes.length);
        record.setMimeType("application/pdf");

        try {
            resumeDao.insert(record);
            LOGGER.log(Level.INFO, "Uploaded PDF resume id={0} for candidateId={1}",
                    new Object[]{record.getId(), candidateId});
            return record;
        } catch (RuntimeException ex) {
            try {
                Files.deleteIfExists(targetPath);
            } catch (IOException cleanupEx) {
                LOGGER.log(Level.WARNING, "Failed cleaning up orphan resume file after DB failure.", cleanupEx);
            }
            throw ex;
        }
    }

    /**
     * Verifies requester ownership (candidate owner, recruiter reviewing applicant, or admin)
     * and resolves the stored PDF file path safely.
     */
    public AuthorizedResume loadForDownload(long resumeId, SessionUser requester) {
        if (requester == null) {
            throw new AccessDeniedException("Please log in to download resumes.");
        }

        ResumeFile resume = resumeDao.findById(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found."));

        boolean allowed = switch (requester.getRole()) {
            case JOB_SEEKER -> resume.getCandidateId() == requester.getId();
            case RECRUITER -> resumeDao.isSharedWithRecruiter(resumeId, requester.getId());
            case ADMIN -> true;
        };

        if (!allowed) {
            throw new AccessDeniedException("You do not have permission to download this resume.");
        }

        Path filePath = uploadDirectory.resolve(resume.getStoredFilename()).normalize();
        if (!filePath.startsWith(uploadDirectory) || !Files.isRegularFile(filePath)) {
            throw new ResourceNotFoundException("Resume file is missing from storage.");
        }

        return new AuthorizedResume(resume, filePath);
    }

    public record AuthorizedResume(ResumeFile metadata, Path filePath) {
    }
}
