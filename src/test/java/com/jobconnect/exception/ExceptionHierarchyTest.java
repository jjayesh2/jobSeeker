package com.jobconnect.exception;

import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

class ExceptionHierarchyTest {

    @Test
    void customExceptionsExposeFriendlyMessagesAndExpectedHttpStatuses() {
        assertEquals(HttpServletResponse.SC_BAD_REQUEST,
                new InvalidInputException("Invalid email").getHttpStatus());
        assertEquals(HttpServletResponse.SC_CONFLICT,
                new DuplicateEmailException("Email already registered").getHttpStatus());
        assertEquals(HttpServletResponse.SC_UNAUTHORIZED,
                new AuthenticationException("Invalid credentials").getHttpStatus());
        assertEquals(HttpServletResponse.SC_BAD_REQUEST,
                new OtpExpiredException("OTP expired").getHttpStatus());
        assertEquals(429,
                new OtpAttemptsExceededException("Too many wrong attempts").getHttpStatus());
        assertEquals(HttpServletResponse.SC_NOT_FOUND,
                new ResourceNotFoundException("Job not found").getHttpStatus());
        assertEquals(HttpServletResponse.SC_FORBIDDEN,
                new AccessDeniedException("Access denied").getHttpStatus());
    }

    @Test
    void dataAccessExceptionWrapsSqlExceptionWithoutExposingSqlDetailsInUserMessage() {
        SQLException sqlEx = new SQLException("Unknown column 'secret_col' in 'field list'");
        DataAccessException dae = new DataAccessException(
                "A database error occurred. Please try again later.",
                sqlEx
        );

        assertInstanceOf(JobConnectException.class, dae);
        assertEquals(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, dae.getHttpStatus());
        assertEquals("A database error occurred. Please try again later.", dae.getMessage());
        assertSame(sqlEx, dae.getCause());
    }

    @Test
    void emailSendExceptionPreservesCauseAndReturnsServerErrorStatus() {
        RuntimeException mailError = new RuntimeException("SMTP timeout");
        EmailSendException ex = new EmailSendException("Could not send verification email.", mailError);

        assertEquals(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ex.getHttpStatus());
        assertEquals("Could not send verification email.", ex.getMessage());
        assertSame(mailError, ex.getCause());
    }
}
