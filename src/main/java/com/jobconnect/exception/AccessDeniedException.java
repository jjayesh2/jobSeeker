package com.jobconnect.exception;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Thrown when an authenticated user attempts an action or resource they do not own or lack role permission for.
 */
public class AccessDeniedException extends JobConnectException {

    public AccessDeniedException(String userMessage) {
        super(userMessage, HttpServletResponse.SC_FORBIDDEN);
    }
}
