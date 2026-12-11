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
 * Handles POST /recruiter/applications/status so recruiters can Shortlist, Accept, or Reject applicants.
 */
@WebServlet(name = "RecruiterApplicationActionServlet", urlPatterns = {"/recruiter/applications/status"})
public class RecruiterApplicationActionServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(RecruiterApplicationActionServlet.class.getName());
    private final RecruiterService recruiterService = new RecruiterService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        SessionUser currentUser = (SessionUser) session.getAttribute(AuthAndRoleFilter.SESSION_USER_ATTR);

        long applicationId = parsePositiveLong(request.getParameter("applicationId"));
        String newStatus = request.getParameter("status");
        String returnTo = resolveSafeReturnPath(request.getParameter("returnTo"),
                request.getParameter("filterJobId"),
                request.getParameter("filterStatus"));

        try {
            recruiterService.updateApplicationStatus(currentUser.getId(), applicationId, newStatus);
            session.setAttribute("flashRecruiterSuccess",
                    "Application status updated to " + newStatus.trim().toUpperCase() + ".");
        } catch (JobConnectException ex) {
            session.setAttribute("flashRecruiterError", ex.getMessage());
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Unexpected error updating application status.", ex);
            session.setAttribute("flashRecruiterError", "Could not update application status right now.");
        }

        response.sendRedirect(request.getContextPath() + returnTo);
    }

    private String resolveSafeReturnPath(String returnTo, String filterJobId, String filterStatus) {
        if ("/recruiter/dashboard".equals(returnTo)) {
            return "/recruiter/dashboard";
        }
        StringBuilder sb = new StringBuilder("/recruiter/applicants");
        boolean hasQuery = false;
        if (filterJobId != null && filterJobId.matches("\\d+")) {
            sb.append("?jobId=").append(filterJobId);
            hasQuery = true;
        }
        if (filterStatus != null && filterStatus.matches("[A-Z_]+")) {
            sb.append(hasQuery ? "&" : "?").append("status=").append(filterStatus);
        }
        return sb.toString();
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
