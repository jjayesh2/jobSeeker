package com.jobconnect.controller;

import com.jobconnect.filter.AuthAndRoleFilter;
import com.jobconnect.model.SessionUser;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Routes authenticated users to their role-specific dashboard.
 */
@WebServlet(name = "DashboardServlet", urlPatterns = {"/dashboard"})
public class DashboardServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        SessionUser user = (session != null)
                ? (SessionUser) session.getAttribute(AuthAndRoleFilter.SESSION_USER_ATTR)
                : null;

        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        String contextPath = request.getContextPath();
        switch (user.getRole()) {
            case JOB_SEEKER -> response.sendRedirect(contextPath + "/seeker/dashboard");
            case RECRUITER -> response.sendRedirect(contextPath + "/recruiter/dashboard");
            case ADMIN -> response.sendRedirect(contextPath + "/admin/dashboard");
        }
    }
}
