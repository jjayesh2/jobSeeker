package com.jobconnect.exception;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Thrown when an email OTP is older than its 5-minute validity window or has been invalidated.
 */
public class OtpExpiredException extends JobConnectException {

    public OtpExpiredException(String userMessage) {
        super(userMessage, HttpServletResponse.SC_BAD_REQUEST);
    }
}
