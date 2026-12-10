package com.jobconnect.service;

import com.jobconnect.dao.JobDao;
import com.jobconnect.exception.InvalidInputException;
import com.jobconnect.exception.ResourceNotFoundException;
import com.jobconnect.model.Job;
import com.jobconnect.model.JobSearchCriteria;
import com.jobconnect.model.PagedResult;

import java.util.List;

/**
 * Validates search criteria and retrieves published jobs for browsing and detail views.
 */
public class JobSearchService {

    private final JobDao jobDao;

    public JobSearchService() {
        this(new JobDao());
    }

    public JobSearchService(JobDao jobDao) {
        this.jobDao = jobDao;
    }

    public PagedResult<Job> searchPublishedJobs(JobSearchCriteria criteria) {
        if (criteria.getSalaryMin() != null && criteria.getSalaryMax() != null
                && criteria.getSalaryMin().compareTo(criteria.getSalaryMax()) > 0) {
            throw new InvalidInputException("Minimum salary cannot be greater than maximum salary.");
        }
        return jobDao.searchPublishedJobs(criteria);
    }

    public Job getPublishedJobOrThrow(long jobId) {
        if (jobId <= 0) {
            throw new ResourceNotFoundException("Job listing not found.");
        }
        return jobDao.findPublishedById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job listing not found or is no longer open."));
    }

    public List<Job> getFeaturedJobs(int limit) {
        return jobDao.findLatestPublished(limit);
    }
}
