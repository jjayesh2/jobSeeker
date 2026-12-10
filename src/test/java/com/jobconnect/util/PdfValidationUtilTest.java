package com.jobconnect.util;

import com.jobconnect.exception.InvalidInputException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PdfValidationUtilTest {

    @Test
    void acceptsValidPdfHeaderWithinTwoMegabytes() {
        byte[] validPdf = "%PDF-1.7\n%...".getBytes();
        assertDoesNotThrow(() -> PdfValidationUtil.validatePdfBytes(validPdf));
        assertTrue(PdfValidationUtil.hasPdfHeader(validPdf));
    }

    @Test
    void rejectsSpoofedNonPdfBytesEvenWithPdfExtension() {
        byte[] fakePdf = "MZ\u0090\u0000This is not a PDF".getBytes();
        assertFalse(PdfValidationUtil.hasPdfHeader(fakePdf));
        assertThrows(InvalidInputException.class, () -> PdfValidationUtil.validatePdfBytes(fakePdf));
    }

    @Test
    void rejectsOversizedPdfAboveTwoMegabytes() {
        byte[] oversized = new byte[PdfValidationUtil.MAX_RESUME_BYTES + 1];
        oversized[0] = 0x25; // %
        oversized[1] = 0x50; // P
        oversized[2] = 0x44; // D
        oversized[3] = 0x46; // F
        oversized[4] = 0x2D; // -
        assertThrows(InvalidInputException.class, () -> PdfValidationUtil.validatePdfBytes(oversized));
    }

    @Test
    void sanitizesFilenamesAndStripsPathTraversal() {
        assertEquals("my_resume.pdf", PdfValidationUtil.sanitizeOriginalFilename("../../evil/my resume.pdf"));
        assertEquals("cv_2026.pdf", PdfValidationUtil.sanitizeOriginalFilename("cv 2026"));
        assertTrue(PdfValidationUtil.generateStoredFilename().endsWith(".pdf"));
    }
}
