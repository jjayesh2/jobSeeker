package com.jobconnect.controller;

import com.jobconnect.model.Job;
import com.jobconnect.service.JobSearchService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Loads featured published jobs for the landing page.
 */
@WebServlet(name = "HomeServlet", urlPatterns = {"/home"})
public class HomeServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(HomeServlet.class.getName());
    private final JobSearchService jobSearchService = new JobSearchService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            List<Job> featuredJobs = jobSearchService.getFeaturedJobs(3);
            request.setAttribute("featuredJobs", featuredJobs);
        } catch (Exception ex) {
            LOGGER.log(Level.WARNING, "Could not load featured jobs for home page.", ex);
            request.setAttribute("featuredJobs", List.of());
        }
        request.getRequestDispatcher("/WEB-INF/views/home.jsp").forward(request, response);
    }
}
