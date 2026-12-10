package com.jobconnect.controller;

import com.jobconnect.exception.JobConnectException;
import com.jobconnect.filter.AuthAndRoleFilter;
import com.jobconnect.model.SessionUser;
import com.jobconnect.service.AuthService;
import com.jobconnect.util.CsrfUtil;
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
 * Handles GET and POST requests for /login with session fixation protection.
 */
@WebServlet(name = "LoginServlet", urlPatterns = {"/login"})
public class LoginServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(LoginServlet.class.getName());
    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(AuthAndRoleFilter.SESSION_USER_ATTR) instanceof SessionUser) {
            response.sendRedirect(request.getContextPath() + "/dashboard");
            return;
        }

        if (session != null) {
            Object flashError = session.getAttribute("flashLoginError");
            if (flashError instanceof String msg) {
                request.setAttribute("errorMessage", msg);
                session.removeAttribute("flashLoginError");
            }
            Object flashSuccess = session.getAttribute("flashLoginSuccess");
            if (flashSuccess instanceof String msg) {
                request.setAttribute("successMessage", msg);
                session.removeAttribute("flashLoginSuccess");
            }
        }

        if ("true".equals(request.getParameter("loggedOut"))) {
            request.setAttribute("successMessage", "You have been logged out safely.");
        }

        request.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String email = request.getParameter("email");
        String password = request.getParameter("password");

        try {
            SessionUser authenticatedUser = authService.authenticate(email, password);

            // Prevent session fixation: destroy any pre-login session and create a brand-new ID
            HttpSession existingSession = request.getSession(false);
            if (existingSession != null) {
                existingSession.invalidate();
            }

            HttpSession freshSession = request.getSession(true);
            freshSession.setAttribute(AuthAndRoleFilter.SESSION_USER_ATTR, authenticatedUser);
            CsrfUtil.rotateToken(freshSession);

            response.sendRedirect(request.getContextPath() + "/dashboard");
        } catch (JobConnectException ex) {
            response.setStatus(ex.getHttpStatus());
            request.setAttribute("errorMessage", ex.getMessage());
            request.setAttribute("email", email);
            request.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(request, response);
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Unexpected error during login.", ex);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("errorMessage", "Unable to log in right now. Please try again.");
            request.setAttribute("email", email);
            request.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(request, response);
        }
    }
}
