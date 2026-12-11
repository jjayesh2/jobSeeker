package com.jobconnect.controller;

import com.jobconnect.exception.JobConnectException;
import com.jobconnect.filter.AuthAndRoleFilter;
import com.jobconnect.model.EmploymentType;
import com.jobconnect.model.Job;
import com.jobconnect.model.JobStatus;
import com.jobconnect.model.SessionUser;
import com.jobconnect.service.RecruiterService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Handles creating (/recruiter/jobs/new) and editing (/recruiter/jobs/edit) recruiter job postings.
 */
@WebServlet(name = "RecruiterJobFormServlet", urlPatterns = {"/recruiter/jobs/new", "/recruiter/jobs/edit"})
public class RecruiterJobFormServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(RecruiterJobFormServlet.class.getName());
    private final RecruiterService recruiterService = new RecruiterService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        SessionUser currentUser = (SessionUser) session.getAttribute(AuthAndRoleFilter.SESSION_USER_ATTR);
        String servletPath = request.getServletPath();

        request.setAttribute("employmentTypes", EmploymentType.values());
        request.setAttribute("jobStatuses", JobStatus.values());

        if ("/recruiter/jobs/edit".equals(servletPath)) {
            long jobId = parsePositiveLong(request.getParameter("id"));
            try {
                Job job = recruiterService.getOwnedJob(currentUser.getId(), jobId);
                request.setAttribute("editMode", true);
                request.setAttribute("jobId", job.getId());
                request.setAttribute("title", job.getTitle());
                request.setAttribute("description", job.getDescription());
                request.setAttribute("location", job.getLocation());
                request.setAttribute("salaryMin", job.getSalaryMin() != null ? job.getSalaryMin().toPlainString() : "");
                request.setAttribute("salaryMax", job.getSalaryMax() != null ? job.getSalaryMax().toPlainString() : "");
                request.setAttribute("selectedType", job.getEmploymentType().name());
                request.setAttribute("selectedStatus", job.getStatus().name());
            } catch (JobConnectException ex) {
                response.sendError(ex.getHttpStatus(), ex.getMessage());
                return;
            }
        } else {
            request.setAttribute("editMode", false);
            request.setAttribute("selectedType", EmploymentType.FULL_TIME.name());
            request.setAttribute("selectedStatus", JobStatus.PUBLISHED.name());
        }

        request.getRequestDispatcher("/WEB-INF/views/recruiter/job-form.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        SessionUser currentUser = (SessionUser) session.getAttribute(AuthAndRoleFilter.SESSION_USER_ATTR);

        String jobIdRaw = request.getParameter("jobId");
        boolean isEdit = "/recruiter/jobs/edit".equals(request.getServletPath())
                || (jobIdRaw != null && !jobIdRaw.isBlank());
        long jobId = parsePositiveLong(jobIdRaw);

        String title = request.getParameter("title");
        String description = request.getParameter("description");
        String location = request.getParameter("location");
        String salaryMin = request.getParameter("salaryMin");
        String salaryMax = request.getParameter("salaryMax");
        String employmentType = request.getParameter("employmentType");
        String status = request.getParameter("status");

        try {
            if (isEdit) {
                recruiterService.updateJob(
                        currentUser.getId(), jobId, title, description, location,
                        salaryMin, salaryMax, employmentType, status
                );
                session.setAttribute("flashRecruiterSuccess", "Job posting updated successfully.");
            } else {
                Job created = recruiterService.createJob(
                        currentUser.getId(), title, description, location,
                        salaryMin, salaryMax, employmentType, status
                );
                session.setAttribute("flashRecruiterSuccess",
                        "Job \"" + created.getTitle() + "\" created with status " + created.getStatus() + ".");
            }
            response.sendRedirect(request.getContextPath() + "/recruiter/jobs");
        } catch (JobConnectException ex) {
            response.setStatus(ex.getHttpStatus());
            request.setAttribute("errorMessage", ex.getMessage());
            request.setAttribute("editMode", isEdit);
            request.setAttribute("jobId", jobId > 0 ? jobId : null);
            request.setAttribute("title", title);
            request.setAttribute("description", description);
            request.setAttribute("location", location);
            request.setAttribute("salaryMin", salaryMin);
            request.setAttribute("salaryMax", salaryMax);
            request.setAttribute("selectedType", employmentType);
            request.setAttribute("selectedStatus", status);
            request.setAttribute("employmentTypes", EmploymentType.values());
            request.setAttribute("jobStatuses", JobStatus.values());
            request.getRequestDispatcher("/WEB-INF/views/recruiter/job-form.jsp").forward(request, response);
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Unexpected error saving job posting.", ex);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            request.setAttribute("errorMessage", "Unable to save job posting right now.");
            request.setAttribute("editMode", isEdit);
            request.setAttribute("employmentTypes", EmploymentType.values());
            request.setAttribute("jobStatuses", JobStatus.values());
            request.getRequestDispatcher("/WEB-INF/views/recruiter/job-form.jsp").forward(request, response);
        }
    }

    private long parsePositiveLong(String raw) {
        if (raw == null || raw.isBlank()) {
            return -1;
        }
        try {
            long val = Long.parseLong(raw.trim());
            return val > 0 ? val : -1;
        } catch (NumberFormatException ex) {
            return -1;
        }
    }
}
