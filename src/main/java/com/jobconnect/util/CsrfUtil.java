package com.jobconnect.util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Generates and verifies per-session CSRF tokens using SecureRandom
 * and constant-time comparison.
 */
public final class CsrfUtil {

    public static final String SESSION_ATTR = "csrfToken";
    public static final String REQUEST_PARAM = "_csrf";

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int TOKEN_BYTES = 32;

    private CsrfUtil() {
        // Utility class
    }

    /**
     * Returns the existing session CSRF token or creates a fresh one if absent.
     */
    public static String getOrCreateToken(HttpSession session) {
        Object existing = session.getAttribute(SESSION_ATTR);
        if (existing instanceof String token && !token.isBlank()) {
            return token;
        }
        byte[] randomBytes = new byte[TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(randomBytes);
        String newToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        session.setAttribute(SESSION_ATTR, newToken);
        return newToken;
    }

    /**
     * Replaces the CSRF token in the session (used when rotating sessions after login).
     */
    public static String rotateToken(HttpSession session) {
        session.removeAttribute(SESSION_ATTR);
        return getOrCreateToken(session);
    }

    /**
     * Validates the submitted _csrf parameter against the token stored in the user's session.
     */
    public static boolean isValid(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }
        Object sessionObj = session.getAttribute(SESSION_ATTR);
        String submitted = request.getParameter(REQUEST_PARAM);
        if (!(sessionObj instanceof String expected) || submitted == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                submitted.getBytes(StandardCharsets.UTF_8)
        );
    }
}
