package com.jobconnect.config;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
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
        try {
            DataSourceConfig.init();
        } catch (Exception ex) {
            // Log concisely without secrets; /db-test will display a friendly configuration hint
            LOGGER.log(Level.WARNING, "Database pool initialization deferred: {0}", ex.getMessage());
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        DataSourceConfig.close();
    }
}
