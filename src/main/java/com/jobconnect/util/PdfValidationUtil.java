package com.jobconnect.util;

import com.jobconnect.exception.InvalidInputException;

import java.nio.file.Paths;
import java.util.UUID;

/**
 * Validates uploaded PDF resumes by size (<= 2 MB) and magic header bytes (%PDF-).
 * Never trusts file extensions alone.
 */
public final class PdfValidationUtil {

    public static final int MAX_RESUME_BYTES = 2 * 1024 * 1024; // 2 MB
    private static final byte[] PDF_MAGIC_HEADER = new byte[]{0x25, 0x50, 0x44, 0x46, 0x2D}; // "%PDF-"

    private PdfValidationUtil() {
        // Utility class
    }

    public static void validatePdfBytes(byte[] fileBytes) {
        if (fileBytes == null || fileBytes.length == 0) {
            throw new InvalidInputException("Please select a non-empty PDF resume to upload.");
        }
        if (fileBytes.length > MAX_RESUME_BYTES) {
            throw new InvalidInputException("Resume file exceeds the maximum allowed size of 2 MB.");
        }
        if (!hasPdfHeader(fileBytes)) {
            throw new InvalidInputException("Invalid file format. Only genuine PDF documents (%PDF- header) are allowed.");
        }
    }

    public static boolean hasPdfHeader(byte[] bytes) {
        if (bytes == null || bytes.length < PDF_MAGIC_HEADER.length) {
            return false;
        }
        for (int i = 0; i < PDF_MAGIC_HEADER.length; i++) {
            if (bytes[i] != PDF_MAGIC_HEADER[i]) {
                return false;
            }
        }
        return true;
    }

    public static String sanitizeOriginalFilename(String rawName) {
        if (rawName == null || rawName.isBlank()) {
            return "resume.pdf";
        }
        String baseName = Paths.get(rawName).getFileName().toString();
        String cleaned = baseName.replaceAll("[^A-Za-z0-9._-]", "_");
        if (cleaned.isBlank() || ".".equals(cleaned) || "..".equals(cleaned)) {
            cleaned = "resume.pdf";
        }
        if (!cleaned.toLowerCase().endsWith(".pdf")) {
            cleaned = cleaned + ".pdf";
        }
        if (cleaned.length() > 180) {
            cleaned = cleaned.substring(0, 176) + ".pdf";
        }
        return cleaned;
    }

    public static String generateStoredFilename() {
        return UUID.randomUUID() + ".pdf";
    }
}
