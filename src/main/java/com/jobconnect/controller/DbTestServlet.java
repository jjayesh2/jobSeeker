package com.jobconnect.controller;

import com.jobconnect.config.DataSourceConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Verifies live MySQL 8 connectivity through HikariCP and JDBC PreparedStatement.
 */
@WebServlet(name = "DbTestServlet", urlPatterns = {"/db-test"})
public class DbTestServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(DbTestServlet.class.getName());

    private static final String SQL_META = "SELECT DATABASE() AS db_name, VERSION() AS mysql_version";
    private static final String SQL_COUNT_JOBS = "SELECT COUNT(*) AS total_jobs FROM jobs";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        boolean connected = false;
        String databaseName = "-";
        String mysqlVersion = "-";
        int totalJobs = 0;
        String errorMessage = null;

        try (Connection conn = DataSourceConfig.getConnection()) {
            try (PreparedStatement metaStmt = conn.prepareStatement(SQL_META);
                 ResultSet metaRs = metaStmt.executeQuery()) {
                if (metaRs.next()) {
                    databaseName = metaRs.getString("db_name");
                    mysqlVersion = metaRs.getString("mysql_version");
                }
            }

            try (PreparedStatement countStmt = conn.prepareStatement(SQL_COUNT_JOBS);
                 ResultSet countRs = countStmt.executeQuery()) {
                if (countRs.next()) {
                    totalJobs = countRs.getInt("total_jobs");
                }
            }

            connected = true;
        } catch (IllegalStateException ex) {
            LOGGER.log(Level.WARNING, "Configuration error during DB test: {0}", ex.getMessage());
            errorMessage = "Database environment variables are missing or incomplete. Check Tomcat / IntelliJ Run Configuration.";
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Database connection test failed.", ex);
            errorMessage = "Could not connect to MySQL 8. Verify MySQL80 is running and schema/user credentials are configured.";
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Unexpected error during DB test.", ex);
            errorMessage = "An unexpected configuration error occurred while testing the database pool.";
        }

        request.setAttribute("connected", connected);
        request.setAttribute("poolName", DataSourceConfig.getPoolName());
        request.setAttribute("databaseName", databaseName);
        request.setAttribute("mysqlVersion", mysqlVersion);
        request.setAttribute("totalJobs", totalJobs);
        request.setAttribute("errorMessage", errorMessage);

        request.getRequestDispatcher("/WEB-INF/views/db-test.jsp").forward(request, response);
    }
}
