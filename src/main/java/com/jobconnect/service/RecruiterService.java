package com.jobconnect.service;

import com.jobconnect.config.DataSourceConfig;
import com.jobconnect.dao.ApplicationDao;
import com.jobconnect.dao.JobDao;
import com.jobconnect.dao.RecruiterProfileDao;
import com.jobconnect.exception.AccessDeniedException;
import com.jobconnect.exception.DataAccessException;
import com.jobconnect.exception.InvalidInputException;
import com.jobconnect.exception.ResourceNotFoundException;
import com.jobconnect.model.ApplicantView;
import com.jobconnect.model.ApplicationStatus;
import com.jobconnect.model.EmploymentType;
import com.jobconnect.model.Job;
import com.jobconnect.model.JobStatus;
import com.jobconnect.model.RecruiterProfile;
import com.jobconnect.util.ValidationUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Business logic for Recruiter company profile, job posting CRUD,
 * applicant viewing, and hiring decision status updates.
 */
public class RecruiterService {

    private static final Logger LOGGER = Logger.getLogger(RecruiterService.class.getName());

    private final RecruiterProfileDao profileDao;
    private final JobDao jobDao;
    private final ApplicationDao applicationDao;

    public RecruiterService() {
        this(new RecruiterProfileDao(), new JobDao(), new ApplicationDao());
    }

    public RecruiterService(RecruiterProfileDao profileDao, JobDao jobDao, ApplicationDao applicationDao) {
        this.profileDao = profileDao;
        this.jobDao = jobDao;
        this.applicationDao = applicationDao;
    }

    public RecruiterProfile getCompanyProfile(long recruiterId) {
        return profileDao.findByUserId(recruiterId)
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter profile not found."));
    }

    public RecruiterProfile updateCompanyProfile(long recruiterId,
                                                   String rawFullName,
                                                   String rawCompanyName,
                                                   String rawWebsite,
                                                   String rawLocation,
                                                   String rawDescription) {

        String fullName = ValidationUtil.requireNonBlank(rawFullName, "Your full name", 120);
        String companyName = ValidationUtil.requireNonBlank(rawCompanyName, "Company name", 150);
        String website = validateOptionalWebsite(rawWebsite);
        String location = cleanOptional(rawLocation, "Company location", 120);
        String description = cleanOptional(rawDescription, "Company description", 4000);

        RecruiterProfile profile = new RecruiterProfile();
        profile.setUserId(recruiterId);
        profile.setFullName(fullName);
        profile.setCompanyName(companyName);
        profile.setCompanyWebsite(website);
        profile.setCompanyLocation(location);
        profile.setCompanyDescription(description);

        try (Connection conn = DataSourceConfig.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                profileDao.updateRecruiterFullName(conn, recruiterId, fullName);
                profileDao.upsertCompanyProfile(conn, profile);
                conn.commit();

                LOGGER.log(Level.INFO, "Updated company profile for recruiterId={0}", recruiterId);
                return getCompanyProfile(recruiterId);
            } catch (RuntimeException ex) {
                rollbackQuietly(conn);
                throw ex;
            } finally {
                restoreAutoCommitQuietly(conn, originalAutoCommit);
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database transaction error updating company profile.", ex);
            throw new DataAccessException("Unable to update company profile right now.", ex);
        }
    }

    public List<Job> getRecruiterJobs(long recruiterId) {
        return jobDao.findByRecruiterId(recruiterId);
    }

    public Job getOwnedJob(long recruiterId, long jobId) {
        if (jobId <= 0) {
            throw new ResourceNotFoundException("Job posting not found.");
        }
        Job job = jobDao.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job posting not found."));
        if (job.getRecruiterId() != recruiterId) {
            throw new AccessDeniedException("You can only view or modify your own job postings.");
        }
        return job;
    }

    public Job createJob(long recruiterId,
                         String rawTitle,
                         String rawDescription,
                         String rawLocation,
                         String rawSalaryMin,
                         String rawSalaryMax,
                         String rawEmploymentType,
                         String rawStatus) {

        Job job = buildValidatedJob(
                recruiterId, rawTitle, rawDescription, rawLocation,
                rawSalaryMin, rawSalaryMax, rawEmploymentType, rawStatus
        );
        long jobId = jobDao.insertJob(job);
        LOGGER.log(Level.INFO, "Created jobId={0} with status={1} by recruiterId={2}",
                new Object[]{jobId, job.getStatus(), recruiterId});
        return job;
    }

    public Job updateJob(long recruiterId,
                         long jobId,
                         String rawTitle,
                         String rawDescription,
                         String rawLocation,
                         String rawSalaryMin,
                         String rawSalaryMax,
                         String rawEmploymentType,
                         String rawStatus) {

        getOwnedJob(recruiterId, jobId);

        Job updated = buildValidatedJob(
                recruiterId, rawTitle, rawDescription, rawLocation,
                rawSalaryMin, rawSalaryMax, rawEmploymentType, rawStatus
        );
        updated.setId(jobId);
        jobDao.updateJob(updated);
        LOGGER.log(Level.INFO, "Updated jobId={0} by recruiterId={1}", new Object[]{jobId, recruiterId});
        return updated;
    }

    public void changeJobStatus(long recruiterId, long jobId, String rawStatus) {
        getOwnedJob(recruiterId, jobId);
        JobStatus status = parseJobStatus(rawStatus);
        jobDao.updateJobStatus(jobId, recruiterId, status);
        LOGGER.log(Level.INFO, "Changed jobId={0} status to {1} by recruiterId={2}",
                new Object[]{jobId, status, recruiterId});
    }

    public void deleteJob(long recruiterId, long jobId) {
        getOwnedJob(recruiterId, jobId);
        jobDao.deleteJob(jobId, recruiterId);
        LOGGER.log(Level.INFO, "Deleted jobId={0} by recruiterId={1}", new Object[]{jobId, recruiterId});
    }

    public List<ApplicantView> getApplicants(long recruiterId, Long jobIdFilter, ApplicationStatus statusFilter) {
        if (jobIdFilter != null) {
            getOwnedJob(recruiterId, jobIdFilter);
        }
        return applicationDao.findApplicantsForRecruiter(recruiterId, jobIdFilter, statusFilter);
    }

    public Map<ApplicationStatus, Integer> getApplicantStatusCounts(long recruiterId) {
        return applicationDao.countByStatusForRecruiter(recruiterId);
    }

    public void updateApplicationStatus(long recruiterId, long applicationId, String rawStatus) {
        if (applicationId <= 0) {
            throw new ResourceNotFoundException("Application not found.");
        }
        ApplicationStatus targetStatus = parseApplicationStatus(rawStatus);

        ApplicationDao.ApplicationOwnership ownership = applicationDao.findApplicationOwnership(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found."));

        if (ownership.recruiterId() != recruiterId) {
            throw new AccessDeniedException("You can only update applicants for your own job postings.");
        }

        applicationDao.updateStatus(applicationId, targetStatus);
        LOGGER.log(Level.INFO, "RecruiterId={0} updated applicationId={1} to status={2}",
                new Object[]{recruiterId, applicationId, targetStatus});
    }

    private Job buildValidatedJob(long recruiterId,
                                  String rawTitle,
                                  String rawDescription,
                                  String rawLocation,
                                  String rawSalaryMin,
                                  String rawSalaryMax,
                                  String rawEmploymentType,
                                  String rawStatus) {

        String title = ValidationUtil.requireNonBlank(rawTitle, "Job title", 150);
        String description = ValidationUtil.requireNonBlank(rawDescription, "Job description", 10000);
        String location = ValidationUtil.requireNonBlank(rawLocation, "Job location", 120);

        BigDecimal salaryMin = parseOptionalSalary(rawSalaryMin, "Minimum salary");
        BigDecimal salaryMax = parseOptionalSalary(rawSalaryMax, "Maximum salary");
        if (salaryMin != null && salaryMax != null && salaryMin.compareTo(salaryMax) > 0) {
            throw new InvalidInputException("Minimum salary cannot be greater than maximum salary.");
        }

        EmploymentType employmentType = EmploymentType.fromNullable(rawEmploymentType);
        if (employmentType == null) {
            throw new InvalidInputException("Please select a valid employment type.");
        }

        JobStatus status = parseJobStatus(rawStatus);

        Job job = new Job();
        job.setRecruiterId(recruiterId);
        job.setTitle(title);
        job.setDescription(description);
        job.setLocation(location);
        job.setSalaryMin(salaryMin);
        job.setSalaryMax(salaryMax);
        job.setEmploymentType(employmentType);
        job.setStatus(status);
        return job;
    }

    private BigDecimal parseOptionalSalary(String raw, String label) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            BigDecimal val = new BigDecimal(raw.trim());
            if (val.compareTo(BigDecimal.ZERO) < 0) {
                throw new InvalidInputException(label + " cannot be negative.");
            }
            return val;
        } catch (NumberFormatException ex) {
            throw new InvalidInputException(label + " must be a valid numeric amount.");
        }
    }

    private JobStatus parseJobStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new InvalidInputException("Job status is required.");
        }
        try {
            return JobStatus.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new InvalidInputException("Invalid job status selected.");
        }
    }

    private ApplicationStatus parseApplicationStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new InvalidInputException("Application status is required.");
        }
        try {
            return ApplicationStatus.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new InvalidInputException("Invalid application status selected.");
        }
    }

    private String validateOptionalWebsite(String raw) {
        String cleaned = cleanOptional(raw, "Company website", 255);
        if (cleaned == null) {
            return null;
        }
        String lower = cleaned.toLowerCase();
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            throw new InvalidInputException("Company website must start with http:// or https://");
        }
        return cleaned;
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
            LOGGER.log(Level.SEVERE, "Failed to rollback recruiter transaction.", ex);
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
