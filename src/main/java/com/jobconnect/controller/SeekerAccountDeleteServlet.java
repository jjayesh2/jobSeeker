package com.jobconnect.controller;

import com.jobconnect.filter.AuthAndRoleFilter;
import com.jobconnect.model.SessionUser;
import com.jobconnect.service.CandidateProfileService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Handles POST /seeker/account-delete to mark a Job Seeker account as DELETION_REQUESTED.
 */
@WebServlet(name = "SeekerAccountDeleteServlet", urlPatterns = {"/seeker/account-delete"})
public class SeekerAccountDeleteServlet extends HttpServlet {

    private final CandidateProfileService profileService = new CandidateProfileService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        SessionUser currentUser = (SessionUser) session.getAttribute(AuthAndRoleFilter.SESSION_USER_ATTR);

        profileService.requestAccountDeletion(currentUser.getId());
        session.invalidate();

        HttpSession fresh = request.getSession(true);
        fresh.setAttribute("flashLoginSuccess",
                "Your account deletion request has been submitted and your session has been closed.");
        response.sendRedirect(request.getContextPath() + "/login");
    }
}
