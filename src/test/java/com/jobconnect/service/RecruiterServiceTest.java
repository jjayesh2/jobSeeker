package com.jobconnect.service;

import com.jobconnect.dao.ApplicationDao;
import com.jobconnect.dao.JobDao;
import com.jobconnect.dao.RecruiterProfileDao;
import com.jobconnect.exception.AccessDeniedException;
import com.jobconnect.exception.InvalidInputException;
import com.jobconnect.model.ApplicationStatus;
import com.jobconnect.model.Job;
import com.jobconnect.model.JobStatus;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RecruiterServiceTest {

    @Test
    void recruiterCannotModifyAnotherRecruitersJob() {
        Job otherRecruitersJob = new Job();
        otherRecruitersJob.setId(55L);
        otherRecruitersJob.setRecruiterId(999L);

        JobDao stubJobDao = new JobDao() {
            @Override
            public Optional<Job> findById(long jobId) {
                return jobId == 55L ? Optional.of(otherRecruitersJob) : Optional.empty();
            }
        };

        RecruiterService service = new RecruiterService(new RecruiterProfileDao(), stubJobDao, new ApplicationDao());

        assertThrows(AccessDeniedException.class, () -> service.getOwnedJob(10L, 55L));
        assertThrows(AccessDeniedException.class, () -> service.deleteJob(10L, 55L));
        assertThrows(AccessDeniedException.class, () -> service.changeJobStatus(10L, 55L, "CLOSED"));
    }

    @Test
    void recruiterCannotUpdateApplicationForAnotherRecruitersJob() {
        ApplicationDao stubAppDao = new ApplicationDao() {
            @Override
            public Optional<ApplicationOwnership> findApplicationOwnership(long applicationId) {
                return Optional.of(new ApplicationOwnership(77L, 55L, 999L, ApplicationStatus.PENDING));
            }
        };

        RecruiterService service = new RecruiterService(new RecruiterProfileDao(), new JobDao(), stubAppDao);

        assertThrows(AccessDeniedException.class,
                () -> service.updateApplicationStatus(10L, 77L, "SHORTLISTED"));
    }

    @Test
    void createJobRejectsInvalidSalaryRangeAndAcceptsValidJob() {
        JobDao stubJobDao = new JobDao() {
            @Override
            public long insertJob(Job job) {
                job.setId(101L);
                return 101L;
            }
        };

        RecruiterService service = new RecruiterService(new RecruiterProfileDao(), stubJobDao, new ApplicationDao());

        assertThrows(InvalidInputException.class, () -> service.createJob(
                10L, "Java Dev", "Build backend services", "Remote",
                "900000", "500000", "FULL_TIME", "PUBLISHED"
        ));

        Job created = service.createJob(
                10L, "Java Dev", "Build backend services", "Remote",
                "500000", "900000", "FULL_TIME", "PUBLISHED"
        );
        assertEquals(101L, created.getId());
        assertEquals(JobStatus.PUBLISHED, created.getStatus());
    }
}
