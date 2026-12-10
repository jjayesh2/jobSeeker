package com.jobconnect.service;

import com.jobconnect.dao.ApplicationDao;
import com.jobconnect.dao.JobDao;
import com.jobconnect.dao.ResumeDao;
import com.jobconnect.exception.AccessDeniedException;
import com.jobconnect.exception.InvalidInputException;
import com.jobconnect.exception.ResourceNotFoundException;
import com.jobconnect.model.Application;
import com.jobconnect.model.ApplicationStatus;
import com.jobconnect.model.Job;
import com.jobconnect.model.ResumeFile;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Handles one-time job applications and candidate application status tracking.
 */
public class ApplicationService {

    private static final Logger LOGGER = Logger.getLogger(ApplicationService.class.getName());

    private final ApplicationDao applicationDao;
    private final JobDao jobDao;
    private final ResumeDao resumeDao;

    public ApplicationService() {
        this(new ApplicationDao(), new JobDao(), new ResumeDao());
    }

    public ApplicationService(ApplicationDao applicationDao, JobDao jobDao, ResumeDao resumeDao) {
        this.applicationDao = applicationDao;
        this.jobDao = jobDao;
        this.resumeDao = resumeDao;
    }

    public Application applyToJob(long candidateId, long jobId, Long resumeFileId, String rawCoverNote) {
        Job job = jobDao.findPublishedById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("This job is not available for applications."));

        if (applicationDao.findByJobAndCandidate(job.getId(), candidateId).isPresent()) {
            throw new InvalidInputException("You have already applied to this job.");
        }

        if (resumeFileId != null) {
            ResumeFile resume = resumeDao.findById(resumeFileId)
                    .orElseThrow(() -> new ResourceNotFoundException("Selected resume file was not found."));
            if (resume.getCandidateId() != candidateId) {
                throw new AccessDeniedException("You can only attach your own uploaded resume.");
            }
        }

        String coverNote = null;
        if (rawCoverNote != null && !rawCoverNote.isBlank()) {
            String trimmed = rawCoverNote.trim();
            if (trimmed.length() > 2000) {
                throw new InvalidInputException("Cover note must not exceed 2000 characters.");
            }
            coverNote = trimmed;
        }

        Application app = new Application();
        app.setJobId(job.getId());
        app.setCandidateId(candidateId);
        app.setResumeFileId(resumeFileId);
        app.setCoverNote(coverNote);
        app.setStatus(ApplicationStatus.PENDING);

        long id = applicationDao.createApplication(app);
        LOGGER.log(Level.INFO, "Submitted application id={0} for jobId={1} by candidateId={2}",
                new Object[]{id, job.getId(), candidateId});
        return app;
    }

    public Optional<Application> getCandidateApplicationForJob(long jobId, long candidateId) {
        return applicationDao.findByJobAndCandidate(jobId, candidateId);
    }

    public List<Application> getCandidateApplications(long candidateId) {
        return applicationDao.findByCandidateId(candidateId);
    }

    public Map<ApplicationStatus, Integer> getCandidateStatusCounts(long candidateId) {
        return applicationDao.countByStatusForCandidate(candidateId);
    }
}
