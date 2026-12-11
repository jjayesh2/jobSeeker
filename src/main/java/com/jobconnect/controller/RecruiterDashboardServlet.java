package com.jobconnect.controller;

import com.jobconnect.filter.AuthAndRoleFilter;
import com.jobconnect.model.ApplicantView;
import com.jobconnect.model.ApplicationStatus;
import com.jobconnect.model.Job;
import com.jobconnect.model.JobStatus;
import com.jobconnect.model.RecruiterProfile;
import com.jobconnect.model.SessionUser;
import com.jobconnect.service.RecruiterService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Recruiter command center showing company profile, job metrics, and applicants awaiting action.
 */
@WebServlet(name = "RecruiterDashboardServlet", urlPatterns = {"/recruiter/dashboard"})
public class RecruiterDashboardServlet extends HttpServlet {

    private final RecruiterService recruiterService = new RecruiterService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        SessionUser currentUser = (SessionUser) session.getAttribute(AuthAndRoleFilter.SESSION_USER_ATTR);

        moveFlash(session, request, "flashRecruiterSuccess", "successMessage");
        moveFlash(session, request, "flashRecruiterError", "errorMessage");

        RecruiterProfile company = recruiterService.getCompanyProfile(currentUser.getId());
        List<Job> jobs = recruiterService.getRecruiterJobs(currentUser.getId());
        List<ApplicantView> allApplicants = recruiterService.getApplicants(currentUser.getId(), null, null);
        Map<ApplicationStatus, Integer> appCounts = recruiterService.getApplicantStatusCounts(currentUser.getId());

        int publishedCount = 0;
        int draftCount = 0;
        int closedCount = 0;
        for (Job job : jobs) {
            if (job.getStatus() == JobStatus.PUBLISHED) {
                publishedCount++;
            } else if (job.getStatus() == JobStatus.DRAFT) {
                draftCount++;
            } else if (job.getStatus() == JobStatus.CLOSED) {
                closedCount++;
            }
        }

        request.setAttribute("company", company);
        request.setAttribute("jobs", jobs);
        request.setAttribute("totalJobs", jobs.size());
        request.setAttribute("publishedJobsCount", publishedCount);
        request.setAttribute("draftJobsCount", draftCount);
        request.setAttribute("closedJobsCount", closedCount);

        request.setAttribute("totalApplicants", allApplicants.size());
        request.setAttribute("pendingCount", appCounts.getOrDefault(ApplicationStatus.PENDING, 0));
        request.setAttribute("shortlistedCount", appCounts.getOrDefault(ApplicationStatus.SHORTLISTED, 0));
        request.setAttribute("acceptedCount", appCounts.getOrDefault(ApplicationStatus.ACCEPTED, 0));
        request.setAttribute("rejectedCount", appCounts.getOrDefault(ApplicationStatus.REJECTED, 0));
        request.setAttribute("recentApplicants",
                allApplicants.size() > 6 ? allApplicants.subList(0, 6) : allApplicants);

        request.getRequestDispatcher("/WEB-INF/views/recruiter/dashboard.jsp").forward(request, response);
    }

    private void moveFlash(HttpSession session, HttpServletRequest request, String sessionKey, String reqKey) {
        Object val = session.getAttribute(sessionKey);
        if (val instanceof String msg) {
            request.setAttribute(reqKey, msg);
            session.removeAttribute(sessionKey);
        }
    }
}
