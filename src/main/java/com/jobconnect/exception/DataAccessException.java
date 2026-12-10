package com.jobconnect.exception;

import jakarta.servlet.http.HttpServletResponse;

import java.sql.SQLException;

/**
 * Wraps low-level SQLException errors inside the DAO layer so SQL details
 * are logged securely on the server and never shown to end users.
 */
public class DataAccessException extends JobConnectException {

    public DataAccessException(String userMessage, SQLException cause) {
        super(userMessage, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, cause);
    }

    public DataAccessException(String userMessage, Throwable cause) {
        super(userMessage, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, cause);
    }
}
