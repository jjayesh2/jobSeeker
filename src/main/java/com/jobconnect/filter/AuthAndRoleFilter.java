package com.jobconnect.filter;

import com.jobconnect.model.Role;
import com.jobconnect.model.SessionUser;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Enforces authentication and role-based authorization on protected routes.
 * A Job Seeker cannot open /recruiter/* or /admin/* pages, and vice versa.
 */
@WebFilter(filterName = "AuthAndRoleFilter", urlPatterns = {"/*"})
public class AuthAndRoleFilter implements Filter {

    public static final String SESSION_USER_ATTR = "currentUser";
    private static final Logger LOGGER = Logger.getLogger(AuthAndRoleFilter.class.getName());

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpReq = (HttpServletRequest) request;
        HttpServletResponse httpRes = (HttpServletResponse) response;

        String contextPath = httpReq.getContextPath();
        String path = httpReq.getRequestURI().substring(contextPath.length());

        Role requiredRole = getRequiredRole(path);
        boolean requiresLogin = requiredRole != null
                || "/dashboard".equals(path)
                || "/logout".equals(path)
                || path.startsWith("/resume/");

        if (!requiresLogin) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = httpReq.getSession(false);
        Object userObj = (session != null) ? session.getAttribute(SESSION_USER_ATTR) : null;

        if (!(userObj instanceof SessionUser currentUser)) {
            HttpSession newSession = httpReq.getSession(true);
            newSession.setAttribute("flashLoginError", "Please log in to access that page.");
            httpRes.sendRedirect(contextPath + "/login");
            return;
        }

        if (requiredRole != null && currentUser.getRole() != requiredRole) {
            LOGGER.log(Level.WARNING, "Access denied: userId={0} with role={1} attempted to access {2}",
                    new Object[]{currentUser.getId(), currentUser.getRole(), path});
            httpRes.sendError(HttpServletResponse.SC_FORBIDDEN,
                    "Access denied: You do not have permission to open this page.");
            return;
        }

        // Prevent browsers from caching protected pages after logout
        httpRes.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        httpRes.setHeader("Pragma", "no-cache");
        httpRes.setDateHeader("Expires", 0);

        chain.doFilter(request, response);
    }

    private Role getRequiredRole(String path) {
        if ("/seeker".equals(path) || path.startsWith("/seeker/")) {
            return Role.JOB_SEEKER;
        }
        if ("/recruiter".equals(path) || path.startsWith("/recruiter/")) {
            return Role.RECRUITER;
        }
        if ("/admin".equals(path) || path.startsWith("/admin/")) {
            return Role.ADMIN;
        }
        return null;
    }
}
