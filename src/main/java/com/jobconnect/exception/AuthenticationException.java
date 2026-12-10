package com.jobconnect.exception;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Thrown when login credentials are wrong, an account is not active, or login is temporarily locked.
 */
public class AuthenticationException extends JobConnectException {

    public AuthenticationException(String userMessage) {
        super(userMessage, HttpServletResponse.SC_UNAUTHORIZED);
    }
}
