package com.jobconnect.exception;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Thrown during registration when an email address is already registered in the database.
 */
public class DuplicateEmailException extends JobConnectException {

    public DuplicateEmailException(String userMessage) {
        super(userMessage, HttpServletResponse.SC_CONFLICT);
    }
}
