package com.jobconnect.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Job Seeker home dashboard (protected by AuthAndRoleFilter for JOB_SEEKER only).
 */
@WebServlet(name = "SeekerDashboardServlet", urlPatterns = {"/seeker/dashboard"})
public class SeekerDashboardServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/seeker/dashboard.jsp").forward(request, response);
    }
}
