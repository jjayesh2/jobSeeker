package com.jobconnect.controller;

import com.jobconnect.exception.JobConnectException;
import com.jobconnect.filter.AuthAndRoleFilter;
import com.jobconnect.model.SessionUser;
import com.jobconnect.service.ApplicationService;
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
 * Handles POST /seeker/apply to submit a one-time application for a published job.
 */
@WebServlet(name = "ApplyJobServlet", urlPatterns = {"/seeker/apply"})
public class ApplyJobServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(ApplyJobServlet.class.getName());
    private final ApplicationService applicationService = new ApplicationService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        SessionUser currentUser = (SessionUser) session.getAttribute(AuthAndRoleFilter.SESSION_USER_ATTR);

        long jobId = parsePositiveLong(request.getParameter("jobId"));
        Long resumeFileId = parseOptionalPositiveLong(request.getParameter("resumeFileId"));
        String coverNote = request.getParameter("coverNote");

        if (jobId <= 0) {
            session.setAttribute("flashApplyError", "Invalid job selected.");
            response.sendRedirect(request.getContextPath() + "/jobs");
            return;
        }

        try {
            applicationService.applyToJob(currentUser.getId(), jobId, resumeFileId, coverNote);
            session.setAttribute("flashApplySuccess",
                    "Application submitted! Current status: PENDING. Track updates in My Applications.");
        } catch (JobConnectException ex) {
            session.setAttribute("flashApplyError", ex.getMessage());
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Unexpected error applying to job.", ex);
            session.setAttribute("flashApplyError", "Could not submit application right now.");
        }

        response.sendRedirect(request.getContextPath() + "/jobs/view?id=" + jobId);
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
}
