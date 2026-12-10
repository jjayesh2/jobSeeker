-- ============================================================================
-- JobConnect Database Schema (MySQL 8.0+)
-- Fully normalized (3NF) schema with primary keys, foreign keys, indexes,
-- and explicit ON DELETE behaviors.
-- ============================================================================

CREATE DATABASE IF NOT EXISTS jobconnect
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE jobconnect;

-- ----------------------------------------------------------------------------
-- 1. users: Central authentication & account state table for all 3 roles
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('JOB_SEEKER', 'RECRUITER', 'ADMIN') NOT NULL,
    status ENUM('PENDING', 'ACTIVE', 'SUSPENDED', 'DELETION_REQUESTED') NOT NULL DEFAULT 'PENDING',
    failed_login_attempts INT NOT NULL DEFAULT 0,
    locked_until TIMESTAMP NULL DEFAULT NULL,
    deletion_requested_at TIMESTAMP NULL DEFAULT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE KEY uq_users_email (email),
    INDEX idx_users_role_status (role, status),
    INDEX idx_users_full_name (full_name)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 2. otp_challenges: Stores HMAC-SHA256 hashes of 6-digit email OTPs
--    Never stores plain OTP codes.
--    ON DELETE CASCADE: If a user is deleted, their OTP records are removed.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS otp_challenges (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    purpose ENUM('REGISTRATION', 'PASSWORD_RESET') NOT NULL,
    otp_hmac CHAR(64) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    attempt_count INT NOT NULL DEFAULT 0,
    is_invalidated BOOLEAN NOT NULL DEFAULT FALSE,
    verified_at TIMESTAMP NULL DEFAULT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_otp_user
        FOREIGN KEY (user_id) REFERENCES users(id)
        ON DELETE CASCADE,

    INDEX idx_otp_lookup (user_id, purpose, is_invalidated, created_at DESC)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 3. candidate_profiles: 1-to-1 profile details for Job Seekers
--    ON DELETE CASCADE: Profile belongs strictly to its user account.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS candidate_profiles (
    user_id BIGINT PRIMARY KEY,
    education VARCHAR(255) NULL,
    experience VARCHAR(255) NULL,
    location VARCHAR(120) NULL,
    summary TEXT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_candidate_user
        FOREIGN KEY (user_id) REFERENCES users(id)
        ON DELETE CASCADE,

    INDEX idx_candidate_location (location)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 4. skills: Master lookup table of normalized skill names (avoids duplicates)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS skills (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(80) NOT NULL,

    UNIQUE KEY uq_skills_name (name)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 5. candidate_skills: Many-to-many join table (candidates <-> skills)
--    ON DELETE CASCADE: Deleting a candidate profile or a skill cleans up links.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS candidate_skills (
    candidate_id BIGINT NOT NULL,
    skill_id BIGINT NOT NULL,

    PRIMARY KEY (candidate_id, skill_id),

    CONSTRAINT fk_cs_candidate
        FOREIGN KEY (candidate_id) REFERENCES candidate_profiles(user_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_cs_skill
        FOREIGN KEY (skill_id) REFERENCES skills(id)
        ON DELETE CASCADE,

    INDEX idx_cs_skill (skill_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 6. recruiter_profiles: 1-to-1 company details for Recruiters
--    ON DELETE CASCADE: Company profile belongs strictly to its recruiter user.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS recruiter_profiles (
    user_id BIGINT PRIMARY KEY,
    company_name VARCHAR(150) NOT NULL,
    company_website VARCHAR(255) NULL,
    company_location VARCHAR(120) NULL,
    company_description TEXT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_recruiter_user
        FOREIGN KEY (user_id) REFERENCES users(id)
        ON DELETE CASCADE,

    INDEX idx_recruiter_company_name (company_name)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 7. jobs: Job postings created by recruiters
--    ON DELETE CASCADE: If a recruiter profile is deleted, their jobs go too.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS jobs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    recruiter_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    description TEXT NOT NULL,
    location VARCHAR(120) NOT NULL,
    salary_min DECIMAL(12, 2) NULL,
    salary_max DECIMAL(12, 2) NULL,
    employment_type ENUM('FULL_TIME', 'PART_TIME', 'CONTRACT', 'INTERNSHIP', 'REMOTE') NOT NULL DEFAULT 'FULL_TIME',
    status ENUM('DRAFT', 'PUBLISHED', 'CLOSED') NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_jobs_recruiter
        FOREIGN KEY (recruiter_id) REFERENCES recruiter_profiles(user_id)
        ON DELETE CASCADE,
    CONSTRAINT chk_jobs_salary_range
        CHECK (salary_min IS NULL OR salary_max IS NULL OR salary_min <= salary_max),

    INDEX idx_jobs_status_created (status, created_at DESC),
    INDEX idx_jobs_title (title),
    INDEX idx_jobs_location (location),
    INDEX idx_jobs_salary (salary_min, salary_max),
    INDEX idx_jobs_recruiter (recruiter_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 8. resume_files: Metadata & disk reference for uploaded PDF resumes
--    Actual PDF bytes live OUTSIDE the webapp folder under a random filename.
--    ON DELETE CASCADE: If a candidate user is deleted, resume metadata goes too.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS resume_files (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    candidate_id BIGINT NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    stored_filename VARCHAR(100) NOT NULL,
    file_size_bytes INT NOT NULL,
    mime_type VARCHAR(100) NOT NULL DEFAULT 'application/pdf',
    uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    UNIQUE KEY uq_resume_stored_filename (stored_filename),
    CONSTRAINT fk_resume_candidate
        FOREIGN KEY (candidate_id) REFERENCES users(id)
        ON DELETE CASCADE,
    CONSTRAINT chk_resume_size
        CHECK (file_size_bytes > 0 AND file_size_bytes <= 2097152),

    INDEX idx_resume_candidate (candidate_id, uploaded_at DESC)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 9. applications: Tracks job applications (one application per job + candidate)
--    ON DELETE CASCADE on job_id and candidate_id: Removing a job or candidate
--    removes its applications.
--    ON DELETE SET NULL on resume_file_id: Removing an old resume file does not
--    erase the candidate's application history.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS applications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    job_id BIGINT NOT NULL,
    candidate_id BIGINT NOT NULL,
    resume_file_id BIGINT NULL,
    cover_note TEXT NULL,
    status ENUM('PENDING', 'SHORTLISTED', 'REJECTED', 'ACCEPTED') NOT NULL DEFAULT 'PENDING',
    applied_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE KEY uq_applications_job_candidate (job_id, candidate_id),

    CONSTRAINT fk_app_job
        FOREIGN KEY (job_id) REFERENCES jobs(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_app_candidate
        FOREIGN KEY (candidate_id) REFERENCES users(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_app_resume
        FOREIGN KEY (resume_file_id) REFERENCES resume_files(id)
        ON DELETE SET NULL,

    INDEX idx_applications_candidate (candidate_id, applied_at DESC),
    INDEX idx_applications_job_status (job_id, status)
) ENGINE=InnoDB;
