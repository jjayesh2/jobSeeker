package com.jobconnect.config;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.SessionCookieConfig;
import jakarta.servlet.annotation.WebListener;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Lifecycle listener triggered automatically by Tomcat when JobConnect starts or stops.
 */
@WebListener
public class AppContextListener implements ServletContextListener {

    private static final Logger LOGGER = Logger.getLogger(AppContextListener.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        configureSessionCookies(sce.getServletContext());
        try {
            DataSourceConfig.init();
        } catch (Exception ex) {
            // Log concisely without secrets; /db-test will display a friendly configuration hint
            LOGGER.log(Level.WARNING, "Database pool initialization deferred: {0}", ex.getMessage());
        }
    }

    private void configureSessionCookies(ServletContext context) {
        SessionCookieConfig cookieConfig = context.getSessionCookieConfig();
        cookieConfig.setHttpOnly(true);
        boolean secureCookies = Boolean.parseBoolean(EnvConfig.getOptional(EnvConfig.COOKIE_SECURE, "false"));
        cookieConfig.setSecure(secureCookies);
        cookieConfig.setAttribute("SameSite", "Lax");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        DataSourceConfig.close();
    }
}
