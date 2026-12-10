package com.jobconnect.exception;

/**
 * Base custom exception for all application-level errors in JobConnect.
 * Carries a safe, user-friendly message and an HTTP status code so Servlets
 * can respond consistently without ever leaking internal technical details.
 */
public class JobConnectException extends RuntimeException {

    private final int httpStatus;

    public JobConnectException(String userMessage, int httpStatus) {
        super(userMessage);
        this.httpStatus = httpStatus;
    }

    public JobConnectException(String userMessage, int httpStatus, Throwable cause) {
        super(userMessage, cause);
        this.httpStatus = httpStatus;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
