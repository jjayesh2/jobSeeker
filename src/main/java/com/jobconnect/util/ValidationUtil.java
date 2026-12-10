package com.jobconnect.util;

import com.jobconnect.exception.InvalidInputException;

import java.util.regex.Pattern;

/**
 * Centralized input validation helpers that throw InvalidInputException with friendly messages.
 */
public final class ValidationUtil {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private static final Pattern HAS_LETTER = Pattern.compile(".*[A-Za-z].*");
    private static final Pattern HAS_DIGIT = Pattern.compile(".*\\d.*");

    private ValidationUtil() {
        // Utility class
    }

    public static String requireNonBlank(String value, String fieldLabel, int maxLength) {
        if (value == null || value.trim().isEmpty()) {
            throw new InvalidInputException(fieldLabel + " is required.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new InvalidInputException(fieldLabel + " must not exceed " + maxLength + " characters.");
        }
        return trimmed;
    }

    public static String requireValidEmail(String rawEmail) {
        String email = requireNonBlank(rawEmail, "Email address", 255).toLowerCase();
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new InvalidInputException("Please enter a valid email address.");
        }
        return email;
    }

    public static void requireStrongPassword(String password, String confirmPassword) {
        if (password == null || password.isEmpty()) {
            throw new InvalidInputException("Password is required.");
        }
        if (password.length() < 8 || password.length() > 72) {
            throw new InvalidInputException("Password must be between 8 and 72 characters.");
        }
        if (!HAS_LETTER.matcher(password).matches() || !HAS_DIGIT.matcher(password).matches()) {
            throw new InvalidInputException("Password must contain at least one letter and one number.");
        }
        if (!password.equals(confirmPassword)) {
            throw new InvalidInputException("Password and confirm password do not match.");
        }
    }
}
