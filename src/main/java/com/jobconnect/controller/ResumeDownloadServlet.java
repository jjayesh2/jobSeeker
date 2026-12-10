package com.jobconnect.controller;

import com.jobconnect.exception.JobConnectException;
import com.jobconnect.filter.AuthAndRoleFilter;
import com.jobconnect.model.SessionUser;
import com.jobconnect.service.ResumeService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;

/**
 * Streams uploaded PDF resumes after verifying user ownership / access rights.
 */
@WebServlet(name = "ResumeDownloadServlet", urlPatterns = {"/resume/download"})
public class ResumeDownloadServlet extends HttpServlet {

    private final ResumeService resumeService = new ResumeService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        SessionUser currentUser = (SessionUser) session.getAttribute(AuthAndRoleFilter.SESSION_USER_ATTR);

        long resumeId = parseId(request.getParameter("id"));
        if (resumeId <= 0) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid resume ID.");
            return;
        }

        try {
            ResumeService.AuthorizedResume authorized = resumeService.loadForDownload(resumeId, currentUser);

            response.setContentType("application/pdf");
            response.setHeader("Content-Disposition",
                    "attachment; filename=\"" + authorized.metadata().getOriginalFilename() + "\"");
            response.setHeader("X-Content-Type-Options", "nosniff");
            response.setContentLengthLong(Files.size(authorized.filePath()));

            try (OutputStream out = response.getOutputStream()) {
                Files.copy(authorized.filePath(), out);
            }
        } catch (JobConnectException ex) {
            response.sendError(ex.getHttpStatus(), ex.getMessage());
        }
    }

    private long parseId(String raw) {
        if (raw == null || raw.isBlank()) {
            return -1;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException ex) {
            return -1;
        }
    }
}
