package com.jobconnect.util;

import at.favre.lib.crypto.bcrypt.BCrypt;

/**
 * Hashes and verifies user passwords using BCrypt (at.favre.lib).
 * Plaintext passwords are never stored or logged.
 */
public final class PasswordUtil {

    private static final int BCRYPT_COST = 12;

    private PasswordUtil() {
        // Utility class
    }

    /**
     * Generates a salted BCrypt hash ($2a$12$...) from a raw password.
     */
    public static String hashPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.isBlank()) {
            throw new IllegalArgumentException("Password must not be blank.");
        }
        return BCrypt.withDefaults().hashToString(BCRYPT_COST, plainPassword.toCharArray());
    }

    /**
     * Verifies a candidate plaintext password against a stored BCrypt hash.
     */
    public static boolean verifyPassword(String plainPassword, String bcryptHash) {
        if (plainPassword == null || plainPassword.isEmpty()
                || bcryptHash == null || bcryptHash.isBlank()) {
            return false;
        }
        BCrypt.Result result = BCrypt.verifyer().verify(plainPassword.toCharArray(), bcryptHash);
        return result.verified;
    }
}
