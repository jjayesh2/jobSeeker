package com.jobconnect.controller;

import com.jobconnect.exception.JobConnectException;
import com.jobconnect.filter.AuthAndRoleFilter;
import com.jobconnect.model.Application;
import com.jobconnect.model.Job;
import com.jobconnect.model.ResumeFile;
import com.jobconnect.model.Role;
import com.jobconnect.model.SessionUser;
import com.jobconnect.service.ApplicationService;
import com.jobconnect.service.JobSearchService;
import com.jobconnect.service.ResumeService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Displays full job details and one-click Job Seeker application status/form.
 */
@WebServlet(name = "JobDetailServlet", urlPatterns = {"/jobs/view"})
public class JobDetailServlet extends HttpServlet {

    private final JobSearchService jobSearchService = new JobSearchService();
    private final ApplicationService applicationService = new ApplicationService();
    private final ResumeService resumeService = new ResumeService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session != null) {
            Object flashSuccess = session.getAttribute("flashApplySuccess");
            if (flashSuccess instanceof String msg) {
                request.setAttribute("successMessage", msg);
                session.removeAttribute("flashApplySuccess");
            }
            Object flashError = session.getAttribute("flashApplyError");
            if (flashError instanceof String msg) {
                request.setAttribute("errorMessage", msg);
                session.removeAttribute("flashApplyError");
            }
        }

        long jobId = parseId(request.getParameter("id"));

        try {
            Job job = jobSearchService.getPublishedJobOrThrow(jobId);
            request.setAttribute("job", job);

            SessionUser currentUser = (session != null)
                    ? (SessionUser) session.getAttribute(AuthAndRoleFilter.SESSION_USER_ATTR)
                    : null;

            if (currentUser != null && currentUser.getRole() == Role.JOB_SEEKER) {
                Optional<Application> existingApp =
                        applicationService.getCandidateApplicationForJob(job.getId(), currentUser.getId());
                existingApp.ifPresent(app -> request.setAttribute("existingApplication", app));

                List<ResumeFile> resumes = resumeService.listCandidateResumes(currentUser.getId());
                request.setAttribute("resumes", resumes);
            }

            request.getRequestDispatcher("/WEB-INF/views/jobs/detail.jsp").forward(request, response);
        } catch (JobConnectException ex) {
            response.setStatus(ex.getHttpStatus());
            request.setAttribute("errorMessage", ex.getMessage());
            request.getRequestDispatcher("/WEB-INF/views/jobs/detail.jsp").forward(request, response);
        }
    }

    private long parseId(String raw) {
        if (raw == null || raw.isBlank()) {
            return -1;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException ex) {
            return -1;
        }
    }
}
