package com.jobconnect.controller;

import com.jobconnect.filter.AuthAndRoleFilter;
import com.jobconnect.model.Application;
import com.jobconnect.model.ApplicationStatus;
import com.jobconnect.model.SessionUser;
import com.jobconnect.service.ApplicationService;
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
 * Displays all job applications and status tracking badges for the logged-in Job Seeker.
 */
@WebServlet(name = "SeekerApplicationsServlet", urlPatterns = {"/seeker/applications"})
public class SeekerApplicationsServlet extends HttpServlet {

    private final ApplicationService applicationService = new ApplicationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        SessionUser currentUser = (SessionUser) session.getAttribute(AuthAndRoleFilter.SESSION_USER_ATTR);

        List<Application> applications = applicationService.getCandidateApplications(currentUser.getId());
        Map<ApplicationStatus, Integer> statusCounts = applicationService.getCandidateStatusCounts(currentUser.getId());

        request.setAttribute("applications", applications);
        request.setAttribute("pendingCount", statusCounts.getOrDefault(ApplicationStatus.PENDING, 0));
        request.setAttribute("shortlistedCount", statusCounts.getOrDefault(ApplicationStatus.SHORTLISTED, 0));
        request.setAttribute("acceptedCount", statusCounts.getOrDefault(ApplicationStatus.ACCEPTED, 0));
        request.setAttribute("rejectedCount", statusCounts.getOrDefault(ApplicationStatus.REJECTED, 0));

        request.getRequestDispatcher("/WEB-INF/views/seeker/applications.jsp").forward(request, response);
    }
}
