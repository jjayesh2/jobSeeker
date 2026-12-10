package com.jobconnect.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilTest {

    @Test
    void hashPasswordCreatesUniqueSaltedBcryptHashAndVerifiesCorrectly() {
        String raw = "SecurePass123";

        String hash1 = PasswordUtil.hashPassword(raw);
        String hash2 = PasswordUtil.hashPassword(raw);

        assertNotEquals(raw, hash1);
        assertTrue(hash1.startsWith("$2a$12$") || hash1.startsWith("$2b$12$"));
        assertNotEquals(hash1, hash2, "BCrypt must generate a unique salt per hash");

        assertTrue(PasswordUtil.verifyPassword(raw, hash1));
        assertTrue(PasswordUtil.verifyPassword(raw, hash2));
        assertFalse(PasswordUtil.verifyPassword("WrongPass123", hash1));
        assertFalse(PasswordUtil.verifyPassword("", hash1));
        assertFalse(PasswordUtil.verifyPassword(null, hash1));
    }

    @Test
    void hashPasswordRejectsBlankInput() {
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hashPassword("   "));
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hashPassword(null));
    }
}
