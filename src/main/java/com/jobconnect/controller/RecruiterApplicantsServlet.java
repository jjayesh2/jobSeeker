package com.jobconnect.controller;

import com.jobconnect.exception.JobConnectException;
import com.jobconnect.filter.AuthAndRoleFilter;
import com.jobconnect.model.ApplicantView;
import com.jobconnect.model.ApplicationStatus;
import com.jobconnect.model.Job;
import com.jobconnect.model.SessionUser;
import com.jobconnect.service.RecruiterService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Displays applicants for the recruiter's own jobs, filterable by jobId and status.
 */
@WebServlet(name = "RecruiterApplicantsServlet", urlPatterns = {"/recruiter/applicants"})
public class RecruiterApplicantsServlet extends HttpServlet {

    private final RecruiterService recruiterService = new RecruiterService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        SessionUser currentUser = (SessionUser) session.getAttribute(AuthAndRoleFilter.SESSION_USER_ATTR);

        moveFlash(session, request, "flashRecruiterSuccess", "successMessage");
        moveFlash(session, request, "flashRecruiterError", "errorMessage");

        Long jobIdFilter = parseOptionalPositiveLong(request.getParameter("jobId"));
        ApplicationStatus statusFilter = parseOptionalStatus(request.getParameter("status"));

        try {
            List<Job> recruiterJobs = recruiterService.getRecruiterJobs(currentUser.getId());
            List<ApplicantView> applicants =
                    recruiterService.getApplicants(currentUser.getId(), jobIdFilter, statusFilter);
            Map<ApplicationStatus, Integer> statusCounts =
                    recruiterService.getApplicantStatusCounts(currentUser.getId());

            request.setAttribute("recruiterJobs", recruiterJobs);
            request.setAttribute("applicants", applicants);
            request.setAttribute("selectedJobId", jobIdFilter);
            request.setAttribute("selectedStatus", statusFilter != null ? statusFilter.name() : "");
            request.setAttribute("statuses", ApplicationStatus.values());

            request.setAttribute("pendingCount", statusCounts.getOrDefault(ApplicationStatus.PENDING, 0));
            request.setAttribute("shortlistedCount", statusCounts.getOrDefault(ApplicationStatus.SHORTLISTED, 0));
            request.setAttribute("acceptedCount", statusCounts.getOrDefault(ApplicationStatus.ACCEPTED, 0));
            request.setAttribute("rejectedCount", statusCounts.getOrDefault(ApplicationStatus.REJECTED, 0));

            request.getRequestDispatcher("/WEB-INF/views/recruiter/applicants.jsp").forward(request, response);
        } catch (JobConnectException ex) {
            response.sendError(ex.getHttpStatus(), ex.getMessage());
        }
    }

    private void moveFlash(HttpSession session, HttpServletRequest request, String sessionKey, String reqKey) {
        Object val = session.getAttribute(sessionKey);
        if (val instanceof String msg) {
            request.setAttribute(reqKey, msg);
            session.removeAttribute(sessionKey);
        }
    }

    private Long parseOptionalPositiveLong(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            long val = Long.parseLong(raw.trim());
            return val > 0 ? val : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private ApplicationStatus parseOptionalStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return ApplicationStatus.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
