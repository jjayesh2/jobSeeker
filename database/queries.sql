-- ============================================================================
-- JobConnect Useful Inspection Queries (for MySQL Workbench)
-- Note: Sensitive hashes (password_hash, otp_hmac) are omitted from SELECT lists.
-- ============================================================================

USE jobconnect;

-- 1. View all users (excluding password_hash)
SELECT
    id,
    full_name,
    email,
    role,
    status,
    failed_login_attempts,
    locked_until,
    created_at
FROM users
ORDER BY created_at DESC;

-- 2. View all jobs with company name
SELECT
    j.id,
    j.title,
    rp.company_name,
    j.location,
    j.salary_min,
    j.salary_max,
    j.employment_type,
    j.status,
    j.created_at
FROM jobs j
INNER JOIN recruiter_profiles rp ON j.recruiter_id = rp.user_id
ORDER BY j.created_at DESC;

-- 3. View all applications with candidate name, job title, and company
SELECT
    a.id AS application_id,
    u.full_name AS candidate_name,
    u.email AS candidate_email,
    j.title AS job_title,
    rp.company_name,
    a.status AS application_status,
    rf.original_filename AS resume_filename,
    a.applied_at
FROM applications a
INNER JOIN users u ON a.candidate_id = u.id
INNER JOIN jobs j ON a.job_id = j.id
INNER JOIN recruiter_profiles rp ON j.recruiter_id = rp.user_id
LEFT JOIN resume_files rf ON a.resume_file_id = rf.id
ORDER BY a.applied_at DESC;

-- 4. View OTP challenge metadata (excluding otp_hmac)
SELECT
    o.id,
    u.email,
    o.purpose,
    o.attempt_count,
    o.is_invalidated,
    o.expires_at,
    o.verified_at,
    o.created_at
FROM otp_challenges o
INNER JOIN users u ON o.user_id = u.id
ORDER BY o.created_at DESC;
