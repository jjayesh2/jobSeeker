package com.jobconnect.util;

import com.jobconnect.exception.InvalidInputException;
import com.jobconnect.model.Role;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidationUtilTest {

    @Test
    void requireValidEmailNormalizesCaseAndRejectsMalformedAddresses() {
        assertEquals("priya@example.com", ValidationUtil.requireValidEmail("  Priya@Example.COM "));
        assertThrows(InvalidInputException.class, () -> ValidationUtil.requireValidEmail("not-an-email"));
        assertThrows(InvalidInputException.class, () -> ValidationUtil.requireValidEmail(""));
    }

    @Test
    void requireStrongPasswordEnforcesLengthCompositionAndMatch() {
        assertDoesNotThrow(() -> ValidationUtil.requireStrongPassword("Pass1234", "Pass1234"));
        assertThrows(InvalidInputException.class, () -> ValidationUtil.requireStrongPassword("short1", "short1"));
        assertThrows(InvalidInputException.class, () -> ValidationUtil.requireStrongPassword("onlyletters", "onlyletters"));
        assertThrows(InvalidInputException.class, () -> ValidationUtil.requireStrongPassword("12345678", "12345678"));
        assertThrows(InvalidInputException.class, () -> ValidationUtil.requireStrongPassword("Pass1234", "Different1"));
    }

    @Test
    void registrationRoleOnlyAllowsJobSeekerOrRecruiter() {
        assertEquals(Role.JOB_SEEKER, Role.fromRegistrationInput("JOB_SEEKER"));
        assertEquals(Role.RECRUITER, Role.fromRegistrationInput("recruiter"));
        assertNull(Role.fromRegistrationInput("ADMIN"));
        assertNull(Role.fromRegistrationInput("SUPERUSER"));
    }
}
