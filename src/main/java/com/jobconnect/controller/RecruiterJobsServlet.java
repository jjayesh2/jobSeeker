package com.jobconnect.controller;

import com.jobconnect.filter.AuthAndRoleFilter;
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

/**
 * Lists all job postings (DRAFT, PUBLISHED, CLOSED) owned by the logged-in recruiter.
 */
@WebServlet(name = "RecruiterJobsServlet", urlPatterns = {"/recruiter/jobs"})
public class RecruiterJobsServlet extends HttpServlet {

    private final RecruiterService recruiterService = new RecruiterService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        SessionUser currentUser = (SessionUser) session.getAttribute(AuthAndRoleFilter.SESSION_USER_ATTR);

        moveFlash(session, request, "flashRecruiterSuccess", "successMessage");
        moveFlash(session, request, "flashRecruiterError", "errorMessage");

        List<Job> jobs = recruiterService.getRecruiterJobs(currentUser.getId());
        request.setAttribute("jobs", jobs);

        request.getRequestDispatcher("/WEB-INF/views/recruiter/jobs.jsp").forward(request, response);
    }

    private void moveFlash(HttpSession session, HttpServletRequest request, String sessionKey, String reqKey) {
        Object val = session.getAttribute(sessionKey);
        if (val instanceof String msg) {
            request.setAttribute(reqKey, msg);
            session.removeAttribute(sessionKey);
        }
    }
}
