package com.jobconnect.controller;

import com.jobconnect.exception.JobConnectException;
import com.jobconnect.filter.AuthAndRoleFilter;
import com.jobconnect.model.SessionUser;
import com.jobconnect.service.RecruiterService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Handles POST actions to change job status (/recruiter/jobs/status) or delete a job (/recruiter/jobs/delete).
 */
@WebServlet(name = "RecruiterJobActionServlet", urlPatterns = {"/recruiter/jobs/status", "/recruiter/jobs/delete"})
public class RecruiterJobActionServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(RecruiterJobActionServlet.class.getName());
    private final RecruiterService recruiterService = new RecruiterService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        SessionUser currentUser = (SessionUser) session.getAttribute(AuthAndRoleFilter.SESSION_USER_ATTR);

        long jobId = parsePositiveLong(request.getParameter("jobId"));
        String returnTo = resolveSafeReturnPath(request.getParameter("returnTo"), "/recruiter/jobs");

        try {
            if ("/recruiter/jobs/delete".equals(request.getServletPath())) {
                recruiterService.deleteJob(currentUser.getId(), jobId);
                session.setAttribute("flashRecruiterSuccess", "Job posting deleted.");
            } else {
                String newStatus = request.getParameter("status");
                recruiterService.changeJobStatus(currentUser.getId(), jobId, newStatus);
                session.setAttribute("flashRecruiterSuccess", "Job status updated to " + newStatus + ".");
            }
        } catch (JobConnectException ex) {
            session.setAttribute("flashRecruiterError", ex.getMessage());
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Unexpected error performing recruiter job action.", ex);
            session.setAttribute("flashRecruiterError", "Could not update job right now.");
        }

        response.sendRedirect(request.getContextPath() + returnTo);
    }

    private String resolveSafeReturnPath(String candidate, String defaultPath) {
        if ("/recruiter/dashboard".equals(candidate) || "/recruiter/jobs".equals(candidate)) {
            return candidate;
        }
        return defaultPath;
    }

    private long parsePositiveLong(String raw) {
        if (raw == null || raw.isBlank()) {
            return -1;
        }
        try {
            long val = Long.parseLong(raw.trim());
            return val > 0 ? val : -1;
        } catch (NumberFormatException ex) {
            return -1;
        }
    }
}
