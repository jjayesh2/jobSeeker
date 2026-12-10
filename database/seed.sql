-- ============================================================================
-- JobConnect Initial Seed Data
-- Creates:
--   1. One ADMIN user (Admin role can ONLY be created via SQL seed)
--   2. One sample RECRUITER user + company profile
--   3. Common normalized skills
--   4. Sample jobs (PUBLISHED and DRAFT)
--
-- NOTE ON PASSWORDS:
--   The password_hash values below are placeholders until Step 2/Step 6 when
--   we add the BCrypt library (at.favre.lib:bcrypt) and generate real $2a$12$
--   hashes for these seeded accounts.
-- ============================================================================

USE jobconnect;

-- 1. Seed Admin Account (ACTIVE)
INSERT IGNORE INTO users (full_name, email, password_hash, role, status)
VALUES (
    'System Administrator',
    'admin@jobconnect.local',
    '$2a$12$PLACEHOLDER.HASH.WILL.BE.GENERATED.IN.STEP.2.OR.6',
    'ADMIN',
    'ACTIVE'
);

-- 2. Seed Sample Recruiter Account (ACTIVE)
INSERT IGNORE INTO users (full_name, email, password_hash, role, status)
VALUES (
    'Aarav Mehta',
    'recruiter@techcorp.local',
    '$2a$12$PLACEHOLDER.HASH.WILL.BE.GENERATED.IN.STEP.2.OR.6',
    'RECRUITER',
    'ACTIVE'
);

SET @recruiter_id = (SELECT id FROM users WHERE email = 'recruiter@techcorp.local' LIMIT 1);

-- 3. Seed Sample Recruiter Company Profile
INSERT IGNORE INTO recruiter_profiles (user_id, company_name, company_website, company_location, company_description)
VALUES (
    @recruiter_id,
    'TechCorp Solutions',
    'https://techcorp.example.com',
    'Bengaluru, India',
    'Enterprise cloud and Java backend engineering studio building scalable developer platforms.'
);

-- 4. Seed Master Skills
INSERT IGNORE INTO skills (name) VALUES
    ('Java'),
    ('Servlets & JSP'),
    ('MySQL'),
    ('HTML5'),
    ('CSS3'),
    ('REST APIs'),
    ('Git'),
    ('Maven'),
    ('Linux'),
    ('Docker');

-- 5. Seed Sample Jobs (only if recruiter has no jobs yet)
INSERT INTO jobs (recruiter_id, title, description, location, salary_min, salary_max, employment_type, status)
SELECT @recruiter_id,
       'Junior Java Backend Developer',
       'Build and maintain web applications using Core Java 17, Servlets, JSP, JDBC, and MySQL 8. Great mentorship for early-career engineers.',
       'Bengaluru, India',
       500000.00,
       800000.00,
       'FULL_TIME',
       'PUBLISHED'
WHERE @recruiter_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM jobs WHERE recruiter_id = @recruiter_id AND title = 'Junior Java Backend Developer');

INSERT INTO jobs (recruiter_id, title, description, location, salary_min, salary_max, employment_type, status)
SELECT @recruiter_id,
       'SQL & Database Intern',
       'Work with our data team to design normalized MySQL 8 schemas, write optimized queries, and manage database backups.',
       'Remote',
       240000.00,
       360000.00,
       'INTERNSHIP',
       'PUBLISHED'
WHERE @recruiter_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM jobs WHERE recruiter_id = @recruiter_id AND title = 'SQL & Database Intern');

INSERT INTO jobs (recruiter_id, title, description, location, salary_min, salary_max, employment_type, status)
SELECT @recruiter_id,
       'Frontend UI Engineer (HTML5 / CSS3)',
       'Craft responsive, accessible user interfaces for modern web portals using clean semantic HTML5 and CSS3.',
       'Pune, India',
       600000.00,
       950000.00,
       'FULL_TIME',
       'PUBLISHED'
WHERE @recruiter_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM jobs WHERE recruiter_id = @recruiter_id AND title = 'Frontend UI Engineer (HTML5 / CSS3)');

INSERT INTO jobs (recruiter_id, title, description, location, salary_min, salary_max, employment_type, status)
SELECT @recruiter_id,
       'Senior Java Systems Architect (Upcoming)',
       'Draft listing for Q3 hiring: lead distributed system design and Tomcat performance tuning.',
       'Hyderabad, India',
       1800000.00,
       2600000.00,
       'FULL_TIME',
       'DRAFT'
WHERE @recruiter_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM jobs WHERE recruiter_id = @recruiter_id AND title = 'Senior Java Systems Architect (Upcoming)');
