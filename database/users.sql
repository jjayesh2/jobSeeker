-- ============================================================================
-- JobConnect MySQL 8 User Setup
-- IMPORTANT: Replace the placeholder passwords below with strong unique
-- passwords BEFORE executing this script in MySQL Workbench or mysql CLI.
-- ============================================================================

-- 1. Admin user for MySQL Workbench (full privileges on jobconnect database)
CREATE USER IF NOT EXISTS 'jobconnect_admin'@'localhost'
    IDENTIFIED BY 'REPLACE_WITH_STRONG_ADMIN_PASSWORD';

GRANT ALL PRIVILEGES ON jobconnect.* TO 'jobconnect_admin'@'localhost' WITH GRANT OPTION;

-- 2. Limited application user for Tomcat / HikariCP (least privilege)
--    Only allowed to read/write row data (no DROP, ALTER, CREATE, or GRANT)
CREATE USER IF NOT EXISTS 'jobconnect_app'@'localhost'
    IDENTIFIED BY 'REPLACE_WITH_STRONG_APP_PASSWORD';

GRANT SELECT, INSERT, UPDATE, DELETE ON jobconnect.* TO 'jobconnect_app'@'localhost';

FLUSH PRIVILEGES;

-- Verify grants
SHOW GRANTS FOR 'jobconnect_admin'@'localhost';
SHOW GRANTS FOR 'jobconnect_app'@'localhost';
