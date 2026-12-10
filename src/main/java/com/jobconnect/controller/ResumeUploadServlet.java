package com.jobconnect.controller;

import com.jobconnect.exception.JobConnectException;
import com.jobconnect.filter.AuthAndRoleFilter;
import com.jobconnect.model.ResumeFile;
import com.jobconnect.model.SessionUser;
import com.jobconnect.service.ResumeService;
import com.jobconnect.util.CsrfUtil;
import com.jobconnect.util.PdfValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Handles multipart PDF resume uploads (<= 2 MB, verified %PDF- magic bytes, saved outside webapp).
 */
@WebServlet(name = "ResumeUploadServlet", urlPatterns = {"/seeker/resume/upload"})
@MultipartConfig(
        fileSizeThreshold = 256 * 1024,
        maxFileSize = PdfValidationUtil.MAX_RESUME_BYTES + 1024,
        maxRequestSize = PdfValidationUtil.MAX_RESUME_BYTES + (512 * 1024)
)
public class ResumeUploadServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(ResumeUploadServlet.class.getName());
    private final ResumeService resumeService = new ResumeService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        SessionUser currentUser = (SessionUser) session.getAttribute(AuthAndRoleFilter.SESSION_USER_ATTR);

        try {
            if (!CsrfUtil.isValidMultipart(request)) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "Invalid or expired security token. Please refresh the page and try again.");
                return;
            }

            Part filePart = request.getPart("resumeFile");
            if (filePart == null || filePart.getSize() == 0) {
                session.setAttribute("flashProfileError", "Please choose a PDF resume file to upload.");
                response.sendRedirect(request.getContextPath() + "/seeker/profile");
                return;
            }

            if (filePart.getSize() > PdfValidationUtil.MAX_RESUME_BYTES) {
                session.setAttribute("flashProfileError", "Resume file exceeds the maximum allowed size of 2 MB.");
                response.sendRedirect(request.getContextPath() + "/seeker/profile");
                return;
            }

            byte[] fileBytes;
            try (InputStream in = filePart.getInputStream()) {
                fileBytes = in.readNBytes(PdfValidationUtil.MAX_RESUME_BYTES + 1);
            }

            ResumeFile saved = resumeService.uploadResume(
                    currentUser.getId(),
                    filePart.getSubmittedFileName(),
                    fileBytes
            );

            session.setAttribute("flashProfileSuccess",
                    "Uploaded \"" + saved.getOriginalFilename() + "\" (" + saved.getFormattedSize() + ") securely.");
        } catch (IllegalStateException ex) {
            // Thrown by Tomcat when @MultipartConfig maxFileSize/maxRequestSize is exceeded
            session.setAttribute("flashProfileError", "Resume file exceeds the maximum allowed size of 2 MB.");
        } catch (JobConnectException ex) {
            session.setAttribute("flashProfileError", ex.getMessage());
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Unexpected error during PDF resume upload.", ex);
            session.setAttribute("flashProfileError", "Unable to upload resume right now. Please try again.");
        }

        response.sendRedirect(request.getContextPath() + "/seeker/profile");
    }
}
