package com.jobconnect.controller;

import com.jobconnect.exception.JobConnectException;
import com.jobconnect.model.User;
import com.jobconnect.service.OtpService;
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
 * Handles GET and POST requests for /verify-otp (activating a PENDING account).
 */
@WebServlet(name = "VerifyOtpServlet", urlPatterns = {"/verify-otp"})
public class VerifyOtpServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(VerifyOtpServlet.class.getName());
    private static final String FLASH_INFO = "flashOtpInfo";
    private static final String FLASH_SUCCESS = "flashOtpSuccess";
    private static final String FLASH_ERROR = "flashOtpError";

    private final OtpService otpService = new OtpService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session != null) {
            moveFlash(session, request, FLASH_INFO, "infoMessage");
            moveFlash(session, request, FLASH_SUCCESS, "successMessage");
            moveFlash(session, request, FLASH_ERROR, "errorMessage");

            Object pendingEmail = session.getAttribute("pendingVerificationEmail");
            if (pendingEmail instanceof String email) {
                request.setAttribute("email", email);
            }
        }

        request.getRequestDispatcher("/WEB-INF/views/verify-otp.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String email = request.getParameter("email");
        String otp = request.getParameter("otp");

        try {
            User activated = otpService.verifyRegistrationOtp(email, otp);

            HttpSession session = request.getSession(true);
            session.removeAttribute("pendingVerificationEmail");
            session.setAttribute("flashLoginSuccess",
                    "Email verified! Account " + activated.getEmail()
                    + " is now ACTIVE. You can log in below.");

            response.sendRedirect(request.getContextPath() + "/login");
        } catch (JobConnectException ex) {
            response.setStatus(ex.getHttpStatus());
            request.setAttribute("errorMessage", ex.getMessage());
            request.setAttribute("email", email);
            request.getRequestDispatcher("/WEB-INF/views/verify-otp.jsp").forward(request, response);
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Unexpected error verifying registration OTP.", ex);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("errorMessage", "Unable to verify OTP right now. Please try again.");
            request.setAttribute("email", email);
            request.getRequestDispatcher("/WEB-INF/views/verify-otp.jsp").forward(request, response);
        }
    }

    private void moveFlash(HttpSession session, HttpServletRequest request, String sessionKey, String reqKey) {
        Object value = session.getAttribute(sessionKey);
        if (value instanceof String message) {
            request.setAttribute(reqKey, message);
            session.removeAttribute(sessionKey);
        }
    }
}
