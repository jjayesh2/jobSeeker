package com.jobconnect.exception;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Thrown when sending an email via Gmail SMTP fails.
 */
public class EmailSendException extends JobConnectException {

    public EmailSendException(String userMessage, Throwable cause) {
        super(userMessage, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, cause);
    }
}
