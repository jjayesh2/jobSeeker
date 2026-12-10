package com.jobconnect.controller;

import com.jobconnect.filter.AuthAndRoleFilter;
import com.jobconnect.model.Application;
import com.jobconnect.model.ApplicationStatus;
import com.jobconnect.model.CandidateProfile;
import com.jobconnect.model.Job;
import com.jobconnect.model.ResumeFile;
import com.jobconnect.model.SessionUser;
import com.jobconnect.service.ApplicationService;
import com.jobconnect.service.CandidateProfileService;
import com.jobconnect.service.JobSearchService;
import com.jobconnect.service.ResumeService;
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
 * Job Seeker home dashboard showing profile readiness, application stats, and recent jobs.
 */
@WebServlet(name = "SeekerDashboardServlet", urlPatterns = {"/seeker/dashboard"})
public class SeekerDashboardServlet extends HttpServlet {

    private final CandidateProfileService profileService = new CandidateProfileService();
    private final ApplicationService applicationService = new ApplicationService();
    private final ResumeService resumeService = new ResumeService();
    private final JobSearchService jobSearchService = new JobSearchService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        SessionUser currentUser = (SessionUser) session.getAttribute(AuthAndRoleFilter.SESSION_USER_ATTR);

        CandidateProfile profile = profileService.getProfile(currentUser.getId());
        List<Application> applications = applicationService.getCandidateApplications(currentUser.getId());
        Map<ApplicationStatus, Integer> statusCounts = applicationService.getCandidateStatusCounts(currentUser.getId());
        List<ResumeFile> resumes = resumeService.listCandidateResumes(currentUser.getId());
        List<Job> recentJobs = jobSearchService.getFeaturedJobs(4);

        request.setAttribute("profile", profile);
        request.setAttribute("totalApplications", applications.size());
        request.setAttribute("recentApplications", applications.size() > 4 ? applications.subList(0, 4) : applications);
        request.setAttribute("pendingCount", statusCounts.getOrDefault(ApplicationStatus.PENDING, 0));
        request.setAttribute("shortlistedCount", statusCounts.getOrDefault(ApplicationStatus.SHORTLISTED, 0));
        request.setAttribute("acceptedCount", statusCounts.getOrDefault(ApplicationStatus.ACCEPTED, 0));
        request.setAttribute("rejectedCount", statusCounts.getOrDefault(ApplicationStatus.REJECTED, 0));
        request.setAttribute("resumesCount", resumes.size());
        request.setAttribute("recentJobs", recentJobs);

        request.getRequestDispatcher("/WEB-INF/views/seeker/dashboard.jsp").forward(request, response);
    }
}
