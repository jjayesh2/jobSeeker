package com.jobconnect.exception;

/**
 * Thrown when a user exceeds the maximum allowed wrong OTP verification attempts (5 tries)
 * or requests a resend during the 60-second cooldown period.
 */
public class OtpAttemptsExceededException extends JobConnectException {

    private static final int HTTP_TOO_MANY_REQUESTS = 429;

    public OtpAttemptsExceededException(String userMessage) {
        super(userMessage, HTTP_TOO_MANY_REQUESTS);
    }
}
