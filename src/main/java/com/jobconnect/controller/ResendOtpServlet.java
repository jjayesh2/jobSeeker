package com.jobconnect.controller;

import com.jobconnect.exception.JobConnectException;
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
 * Handles POST /resend-otp requests with 60-second cooldown and old-OTP invalidation.
 */
@WebServlet(name = "ResendOtpServlet", urlPatterns = {"/resend-otp"})
public class ResendOtpServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(ResendOtpServlet.class.getName());

    private final OtpService otpService = new OtpService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String email = request.getParameter("email");

        try {
            otpService.resendRegistrationOtp(email);

            HttpSession session = request.getSession(true);
            session.setAttribute("pendingVerificationEmail", email.trim().toLowerCase());
            session.setAttribute("flashOtpInfo",
                    "A new 6-digit verification code has been sent to " + email.trim().toLowerCase()
                    + ". Any older codes are now invalid.");

            response.sendRedirect(request.getContextPath() + "/verify-otp");
        } catch (JobConnectException ex) {
            response.setStatus(ex.getHttpStatus());
            request.setAttribute("errorMessage", ex.getMessage());
            request.setAttribute("email", email);
            request.getRequestDispatcher("/WEB-INF/views/verify-otp.jsp").forward(request, response);
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Unexpected error resending OTP.", ex);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("errorMessage", "Could not resend verification code right now.");
            request.setAttribute("email", email);
            request.getRequestDispatcher("/WEB-INF/views/verify-otp.jsp").forward(request, response);
        }
    }
}
