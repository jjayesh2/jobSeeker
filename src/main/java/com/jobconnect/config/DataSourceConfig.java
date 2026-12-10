package com.jobconnect.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Manages the single application-wide HikariCP JDBC connection pool for MySQL 8.
 */
public final class DataSourceConfig {

    private static final Logger LOGGER = Logger.getLogger(DataSourceConfig.class.getName());
    private static HikariDataSource dataSource;

    private DataSourceConfig() {
        // Utility class; prevent instantiation
    }

    /**
     * Initializes the HikariCP pool using environment variables if not already started.
     */
    public static synchronized void init() {
        if (dataSource != null && !dataSource.isClosed()) {
            return;
        }

        String jdbcUrl = EnvConfig.getRequired(EnvConfig.DB_URL);
        String username = EnvConfig.getRequired(EnvConfig.DB_USER);
        String password = EnvConfig.getRequired(EnvConfig.DB_PASSWORD);

        HikariConfig config = new HikariConfig();
        config.setPoolName("JobConnectPool");
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");
        config.setJdbcUrl(jdbcUrl);
        config.setUsername(username);
        config.setPassword(password);

        // Pool sizing & timeouts suitable for local development and small-to-medium traffic
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setConnectionTimeout(10_000);
        config.setIdleTimeout(300_000);
        config.setMaxLifetime(1_800_000);

        // MySQL PreparedStatement caching for better performance
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        config.addDataSourceProperty("useServerPrepStmts", "true");

        dataSource = new HikariDataSource(config);
        LOGGER.log(Level.INFO, "HikariCP connection pool [JobConnectPool] initialized successfully.");
    }

    /**
     * Borrows a JDBC Connection from the HikariCP pool.
     * Always wrap the returned Connection in try-with-resources so it returns to the pool.
     */
    public static Connection getConnection() throws SQLException {
        if (dataSource == null || dataSource.isClosed()) {
            init();
        }
        return dataSource.getConnection();
    }

    /**
     * Returns the pool name for diagnostics.
     */
    public static String getPoolName() {
        return (dataSource != null) ? dataSource.getPoolName() : "Not initialized";
    }

    /**
     * Closes the HikariCP pool cleanly when Tomcat shuts down or undeploys the app.
     */
    public static synchronized void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            LOGGER.log(Level.INFO, "HikariCP connection pool [JobConnectPool] closed.");
        }
    }
}
