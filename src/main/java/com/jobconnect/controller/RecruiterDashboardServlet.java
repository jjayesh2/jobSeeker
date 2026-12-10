package com.jobconnect.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Recruiter home dashboard (protected by AuthAndRoleFilter for RECRUITER only).
 */
@WebServlet(name = "RecruiterDashboardServlet", urlPatterns = {"/recruiter/dashboard"})
public class RecruiterDashboardServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/recruiter/dashboard.jsp").forward(request, response);
    }
}
