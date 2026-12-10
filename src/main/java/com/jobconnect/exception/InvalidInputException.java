package com.jobconnect.exception;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Thrown when user-submitted form fields, query parameters, or uploaded files fail validation.
 */
public class InvalidInputException extends JobConnectException {

    public InvalidInputException(String userMessage) {
        super(userMessage, HttpServletResponse.SC_BAD_REQUEST);
    }
}
