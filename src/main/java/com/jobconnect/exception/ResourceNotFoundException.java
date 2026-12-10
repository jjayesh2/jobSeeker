package com.jobconnect.exception;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Thrown when a requested job, user, application, or resume file does not exist.
 */
public class ResourceNotFoundException extends JobConnectException {

    public ResourceNotFoundException(String userMessage) {
        super(userMessage, HttpServletResponse.SC_NOT_FOUND);
    }
}
