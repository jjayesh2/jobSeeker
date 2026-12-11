package com.jobconnect.controller;

import com.jobconnect.exception.JobConnectException;
import com.jobconnect.filter.AuthAndRoleFilter;
import com.jobconnect.model.RecruiterProfile;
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
 * Handles GET and POST /recruiter/company to create/update company details.
 */
@WebServlet(name = "RecruiterCompanyServlet", urlPatterns = {"/recruiter/company"})
public class RecruiterCompanyServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(RecruiterCompanyServlet.class.getName());
    private final RecruiterService recruiterService = new RecruiterService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        SessionUser currentUser = (SessionUser) session.getAttribute(AuthAndRoleFilter.SESSION_USER_ATTR);

        Object flash = session.getAttribute("flashCompanySuccess");
        if (flash instanceof String msg) {
            request.setAttribute("successMessage", msg);
            session.removeAttribute("flashCompanySuccess");
        }

        RecruiterProfile profile = recruiterService.getCompanyProfile(currentUser.getId());
        request.setAttribute("profile", profile);

        request.getRequestDispatcher("/WEB-INF/views/recruiter/company.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        SessionUser currentUser = (SessionUser) session.getAttribute(AuthAndRoleFilter.SESSION_USER_ATTR);

        String fullName = request.getParameter("fullName");
        String companyName = request.getParameter("companyName");
        String companyWebsite = request.getParameter("companyWebsite");
        String companyLocation = request.getParameter("companyLocation");
        String companyDescription = request.getParameter("companyDescription");

        try {
            RecruiterProfile updated = recruiterService.updateCompanyProfile(
                    currentUser.getId(),
                    fullName,
                    companyName,
                    companyWebsite,
                    companyLocation,
                    companyDescription
            );

            session.setAttribute(AuthAndRoleFilter.SESSION_USER_ATTR,
                    new SessionUser(currentUser.getId(), updated.getFullName(), currentUser.getEmail(), currentUser.getRole()));
            session.setAttribute("flashCompanySuccess", "Company profile updated successfully.");
            response.sendRedirect(request.getContextPath() + "/recruiter/company");
        } catch (JobConnectException ex) {
            response.setStatus(ex.getHttpStatus());
            request.setAttribute("errorMessage", ex.getMessage());

            RecruiterProfile fallback = new RecruiterProfile();
            fallback.setUserId(currentUser.getId());
            fallback.setEmail(currentUser.getEmail());
            fallback.setFullName(fullName);
            fallback.setCompanyName(companyName);
            fallback.setCompanyWebsite(companyWebsite);
            fallback.setCompanyLocation(companyLocation);
            fallback.setCompanyDescription(companyDescription);
            request.setAttribute("profile", fallback);
            request.getRequestDispatcher("/WEB-INF/views/recruiter/company.jsp").forward(request, response);
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Unexpected error updating recruiter company profile.", ex);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("errorMessage", "Unable to update company profile right now.");
            request.setAttribute("profile", recruiterService.getCompanyProfile(currentUser.getId()));
            request.getRequestDispatcher("/WEB-INF/views/recruiter/company.jsp").forward(request, response);
        }
    }
}
