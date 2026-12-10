package com.jobconnect.controller;

import com.jobconnect.exception.JobConnectException;
import com.jobconnect.model.EmploymentType;
import com.jobconnect.model.Job;
import com.jobconnect.model.JobSearchCriteria;
import com.jobconnect.model.PagedResult;
import com.jobconnect.service.JobSearchService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

/**
 * Handles GET /jobs with title, company, location, salary range, employment type filters, and pagination.
 */
@WebServlet(name = "JobListServlet", urlPatterns = {"/jobs"})
public class JobListServlet extends HttpServlet {

    private final JobSearchService jobSearchService = new JobSearchService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String title = request.getParameter("title");
        String company = request.getParameter("company");
        String location = request.getParameter("location");
        String salaryMinRaw = request.getParameter("salaryMin");
        String salaryMaxRaw = request.getParameter("salaryMax");
        String typeRaw = request.getParameter("employmentType");
        String pageRaw = request.getParameter("page");

        JobSearchCriteria criteria = new JobSearchCriteria();
        criteria.setTitle(title);
        criteria.setCompany(company);
        criteria.setLocation(location);
        criteria.setEmploymentType(EmploymentType.fromNullable(typeRaw));
        criteria.setPage(parsePage(pageRaw));

        request.setAttribute("title", title);
        request.setAttribute("company", company);
        request.setAttribute("location", location);
        request.setAttribute("salaryMin", salaryMinRaw);
        request.setAttribute("salaryMax", salaryMaxRaw);
        request.setAttribute("selectedType", typeRaw);
        request.setAttribute("employmentTypes", EmploymentType.values());

        try {
            criteria.setSalaryMin(parseSalary(salaryMinRaw, "Minimum salary"));
            criteria.setSalaryMax(parseSalary(salaryMaxRaw, "Maximum salary"));

            PagedResult<Job> result = jobSearchService.searchPublishedJobs(criteria);
            request.setAttribute("result", result);
        } catch (JobConnectException ex) {
            response.setStatus(ex.getHttpStatus());
            request.setAttribute("errorMessage", ex.getMessage());
            request.setAttribute("result", new PagedResult<>(List.of(), 1, JobSearchCriteria.DEFAULT_PAGE_SIZE, 0));
        } catch (IllegalArgumentException ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("errorMessage", ex.getMessage());
            request.setAttribute("result", new PagedResult<>(List.of(), 1, JobSearchCriteria.DEFAULT_PAGE_SIZE, 0));
        }

        request.getRequestDispatcher("/WEB-INF/views/jobs/list.jsp").forward(request, response);
    }

    private int parsePage(String raw) {
        if (raw == null || raw.isBlank()) {
            return 1;
        }
        try {
            return Math.max(1, Integer.parseInt(raw.trim()));
        } catch (NumberFormatException ex) {
            return 1;
        }
    }

    private BigDecimal parseSalary(String raw, String label) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            BigDecimal value = new BigDecimal(raw.trim());
            if (value.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException(label + " cannot be negative.");
            }
            return value;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(label + " must be a valid number.");
        }
    }
}
