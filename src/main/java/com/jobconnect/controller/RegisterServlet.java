package com.jobconnect.controller;

import com.jobconnect.exception.JobConnectException;
import com.jobconnect.model.User;
import com.jobconnect.service.RegistrationService;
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
 * Handles GET and POST requests for /register (user account creation in PENDING status).
 */
@WebServlet(name = "RegisterServlet", urlPatterns = {"/register"})
public class RegisterServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(RegisterServlet.class.getName());
    private static final String FLASH_SUCCESS = "flashRegistrationSuccess";

    private final RegistrationService registrationService = new RegistrationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session != null) {
            Object flash = session.getAttribute(FLASH_SUCCESS);
            if (flash instanceof String message) {
                request.setAttribute("successMessage", message);
                session.removeAttribute(FLASH_SUCCESS);
            }
        }

        request.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String fullName = request.getParameter("fullName");
        String email = request.getParameter("email");
        String password = request.getParameter("password");
        String confirmPassword = request.getParameter("confirmPassword");
        String role = request.getParameter("role");

        try {
            User created = registrationService.register(fullName, email, password, confirmPassword, role);

            HttpSession session = request.getSession(true);
            session.setAttribute("pendingVerificationEmail", created.getEmail());
            session.setAttribute("flashOtpInfo",
                    "Account created! We sent a 6-digit verification code to " + created.getEmail()
                    + ". Enter it below within 5 minutes to activate your account.");

            response.sendRedirect(request.getContextPath() + "/verify-otp");
        } catch (JobConnectException ex) {
            response.setStatus(ex.getHttpStatus());
            request.setAttribute("errorMessage", ex.getMessage());
            request.setAttribute("fullName", fullName);
            request.setAttribute("email", email);
            request.setAttribute("selectedRole", role);
            request.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(request, response);
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Unexpected error in RegisterServlet.", ex);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("errorMessage", "Something went wrong while creating your account. Please try again.");
            request.setAttribute("fullName", fullName);
            request.setAttribute("email", email);
            request.setAttribute("selectedRole", role);
            request.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(request, response);
        }
    }
}
