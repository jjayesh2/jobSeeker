package com.jobconnect.controller;

import com.jobconnect.exception.JobConnectException;
import com.jobconnect.filter.AuthAndRoleFilter;
import com.jobconnect.model.CandidateProfile;
import com.jobconnect.model.ResumeFile;
import com.jobconnect.model.SessionUser;
import com.jobconnect.service.CandidateProfileService;
import com.jobconnect.service.ResumeService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Handles GET and POST /seeker/profile for profile details, normalized skills, and resumes.
 */
@WebServlet(name = "SeekerProfileServlet", urlPatterns = {"/seeker/profile"})
public class SeekerProfileServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(SeekerProfileServlet.class.getName());

    private final CandidateProfileService profileService = new CandidateProfileService();
    private final ResumeService resumeService = new ResumeService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        SessionUser currentUser = (SessionUser) session.getAttribute(AuthAndRoleFilter.SESSION_USER_ATTR);

        moveFlash(session, request, "flashProfileSuccess", "successMessage");
        moveFlash(session, request, "flashProfileError", "errorMessage");

        CandidateProfile profile = profileService.getProfile(currentUser.getId());
        populateViewAttributes(request, currentUser.getId(), profile);

        request.getRequestDispatcher("/WEB-INF/views/seeker/profile.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        SessionUser currentUser = (SessionUser) session.getAttribute(AuthAndRoleFilter.SESSION_USER_ATTR);

        String fullName = request.getParameter("fullName");
        String education = request.getParameter("education");
        String experience = request.getParameter("experience");
        String location = request.getParameter("location");
        String summary = request.getParameter("summary");
        String skillsCsv = request.getParameter("skills");

        try {
            CandidateProfile updated = profileService.updateProfile(
                    currentUser.getId(),
                    fullName,
                    education,
                    experience,
                    location,
                    summary,
                    skillsCsv
            );

            // Keep session display name in sync if fullName changed
            session.setAttribute(AuthAndRoleFilter.SESSION_USER_ATTR,
                    new SessionUser(currentUser.getId(), updated.getFullName(), currentUser.getEmail(), currentUser.getRole()));

            session.setAttribute("flashProfileSuccess", "Profile and skills saved successfully.");
            response.sendRedirect(request.getContextPath() + "/seeker/profile");
        } catch (JobConnectException ex) {
            response.setStatus(ex.getHttpStatus());
            request.setAttribute("errorMessage", ex.getMessage());

            CandidateProfile fallback = new CandidateProfile();
            fallback.setUserId(currentUser.getId());
            fallback.setEmail(currentUser.getEmail());
            fallback.setFullName(fullName);
            fallback.setEducation(education);
            fallback.setExperience(experience);
            fallback.setLocation(location);
            fallback.setSummary(summary);
            populateViewAttributes(request, currentUser.getId(), fallback);
            request.setAttribute("skillsCsvOverride", skillsCsv);

            request.getRequestDispatcher("/WEB-INF/views/seeker/profile.jsp").forward(request, response);
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Unexpected error updating candidate profile.", ex);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("errorMessage", "Unable to save profile changes right now.");
            populateViewAttributes(request, currentUser.getId(), profileService.getProfile(currentUser.getId()));
            request.getRequestDispatcher("/WEB-INF/views/seeker/profile.jsp").forward(request, response);
        }
    }

    private void populateViewAttributes(HttpServletRequest request, long userId, CandidateProfile profile) {
        List<ResumeFile> resumes = resumeService.listCandidateResumes(userId);
        List<String> skillSuggestions = profileService.getSkillSuggestions();
        request.setAttribute("profile", profile);
        request.setAttribute("resumes", resumes);
        request.setAttribute("skillSuggestions", skillSuggestions);
    }

    private void moveFlash(HttpSession session, HttpServletRequest request, String sessionKey, String reqKey) {
        Object val = session.getAttribute(sessionKey);
        if (val instanceof String msg) {
            request.setAttribute(reqKey, msg);
            session.removeAttribute(sessionKey);
        }
    }
}
