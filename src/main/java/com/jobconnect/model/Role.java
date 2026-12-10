package com.jobconnect.model;

/**
 * User roles supported by JobConnect.
 * ADMIN accounts can only be created via SQL seed scripts, never public registration.
 */
public enum Role {
    JOB_SEEKER,
    RECRUITER,
    ADMIN;

    public static Role fromRegistrationInput(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toUpperCase();
        if ("JOB_SEEKER".equals(normalized)) {
            return JOB_SEEKER;
        }
        if ("RECRUITER".equals(normalized)) {
            return RECRUITER;
        }
        return null;
    }
}
