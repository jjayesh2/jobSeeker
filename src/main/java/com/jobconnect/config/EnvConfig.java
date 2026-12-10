package com.jobconnect.config;

/**
 * Reads application configuration from operating system or IDE environment variables.
 * Secrets (database credentials, Gmail credentials, OTP secret key) must never be hardcoded.
 */
public final class EnvConfig {

    public static final String DB_URL = "JOBCONNECT_DB_URL";
    public static final String DB_USER = "JOBCONNECT_DB_USER";
    public static final String DB_PASSWORD = "JOBCONNECT_DB_PASSWORD";

    public static final String MAIL_USERNAME = "JOBCONNECT_MAIL_USERNAME";
    public static final String MAIL_APP_PASSWORD = "JOBCONNECT_MAIL_APP_PASSWORD";
    public static final String OTP_SECRET_KEY = "JOBCONNECT_OTP_SECRET";
    public static final String COOKIE_SECURE = "JOBCONNECT_COOKIE_SECURE";
    public static final String UPLOAD_DIR = "JOBCONNECT_UPLOAD_DIR";

    private EnvConfig() {
        // Utility class; prevent instantiation
    }

    /**
     * Returns the trimmed value of a required environment variable, or throws if missing/blank.
     */
    public static String getRequired(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Missing required environment variable: " + name
                    + ". Configure it in IntelliJ Run Configuration or Windows Environment Variables."
            );
        }
        return value.trim();
    }

    /**
     * Returns an optional environment variable value, or the fallback if unset/blank.
     */
    public static String getOptional(String name, String defaultValue) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return value.trim();
    }
}
