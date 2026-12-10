# JobConnect Database ER Diagram & Design Explanation

## Entity-Relationship Diagram

```mermaid
erDiagram
    users ||--o{ otp_challenges : "receives"
    users ||--o| candidate_profiles : "has (JOB_SEEKER)"
    users ||--o| recruiter_profiles : "has (RECRUITER)"
    users ||--o{ resume_files : "uploads"
    users ||--o{ applications : "submits"

    candidate_profiles ||--o{ candidate_skills : "lists"
    skills ||--o{ candidate_skills : "assigned_to"

    recruiter_profiles ||--o{ jobs : "posts"
    jobs ||--o{ applications : "receives"
    resume_files ||--o{ applications : "attached_to"

    users {
        BIGINT id PK
        VARCHAR full_name
        VARCHAR email UK
        VARCHAR password_hash
        ENUM role
        ENUM status
        INT failed_login_attempts
        TIMESTAMP locked_until
        TIMESTAMP deletion_requested_at
        TIMESTAMP created_at
        TIMESTAMP updated_at
    }

    otp_challenges {
        BIGINT id PK
        BIGINT user_id FK
        ENUM purpose
        CHAR otp_hmac
        TIMESTAMP expires_at
        INT attempt_count
        BOOLEAN is_invalidated
        TIMESTAMP verified_at
        TIMESTAMP created_at
    }

    candidate_profiles {
        BIGINT user_id PK,FK
        VARCHAR education
        VARCHAR experience
        VARCHAR location
        TEXT summary
        TIMESTAMP updated_at
    }

    skills {
        BIGINT id PK
        VARCHAR name UK
    }

    candidate_skills {
        BIGINT candidate_id PK,FK
        BIGINT skill_id PK,FK
    }

    recruiter_profiles {
        BIGINT user_id PK,FK
        VARCHAR company_name
        VARCHAR company_website
        VARCHAR company_location
        TEXT company_description
        TIMESTAMP updated_at
    }

    jobs {
        BIGINT id PK
        BIGINT recruiter_id FK
        VARCHAR title
        TEXT description
        VARCHAR location
        DECIMAL salary_min
        DECIMAL salary_max
        ENUM employment_type
        ENUM status
        TIMESTAMP created_at
        TIMESTAMP updated_at
    }

    resume_files {
        BIGINT id PK
        BIGINT candidate_id FK
        VARCHAR original_filename
        VARCHAR stored_filename UK
        INT file_size_bytes
        VARCHAR mime_type
        TIMESTAMP uploaded_at
    }

    applications {
        BIGINT id PK
        BIGINT job_id FK
        BIGINT candidate_id FK
        BIGINT resume_file_id FK
        TEXT cover_note
        ENUM status
        TIMESTAMP applied_at
        TIMESTAMP updated_at
    }
```

## Why Each Design Choice Was Made

### 1. Normalization (3rd Normal Form)
- **User accounts vs. role profiles**: Login credentials (`email`, `password_hash`, `role`, `status`) stay in `users`, while role-specific fields live in `candidate_profiles` or `recruiter_profiles`. A recruiter never has blank `education` columns, and a job seeker never has blank `company_name` columns.
- **Many-to-many skills (`skills` + `candidate_skills`)**: Storing `"Java, MySQL"` in one comma-separated text column breaks 1st Normal Form and makes searching/filtering slow. Instead, `skills` holds each unique skill name once, and `candidate_skills` connects candidates and skills using a composite primary key `(candidate_id, skill_id)` so the same skill cannot be added twice to the same candidate.

### 2. Primary Keys & Foreign Keys
- **`users.id` (`AUTO_INCREMENT BIGINT`)**: Numeric surrogate key used by child tables so joins are fast and changing a user's name/email never requires updating foreign keys.
- **Shared Primary Keys (`candidate_profiles.user_id`, `recruiter_profiles.user_id`)**: Making `user_id` both the Primary Key and Foreign Key enforces a strict **1-to-1** relationship at the database level—one user can have at most one profile.
- **Unique Constraints**:
  - `users(email)`: Prevents duplicate accounts with the same email.
  - `applications(job_id, candidate_id)`: Enforces at the database level that a candidate can apply to each job **only once**.
  - `resume_files(stored_filename)`: Guarantees no two uploaded files share the same disk filename.

### 3. `ON DELETE` Choices
- **`ON DELETE CASCADE`** on `otp_challenges.user_id`, `candidate_profiles.user_id`, `recruiter_profiles.user_id`, `candidate_skills.candidate_id`, `candidate_skills.skill_id`, `jobs.recruiter_id`, `resume_files.candidate_id`, `applications.job_id`, and `applications.candidate_id`: Child records make no sense without their parent. If a user or job is deleted, MySQL automatically removes orphan child rows.
- **`ON DELETE SET NULL`** on `applications.resume_file_id`: If a candidate deletes or replaces an old resume file, their existing job application record remains intact instead of disappearing.

### 4. Search Indexes
- `users(role, status)` and `users(full_name)`: Speeds up Admin user filtering and search.
- `otp_challenges(user_id, purpose, is_invalidated, created_at DESC)`: Speeds up finding the newest active OTP and checking the 60-second resend cooldown.
- `jobs(status, created_at DESC)`, `jobs(title)`, `jobs(location)`, `jobs(salary_min, salary_max)`: Speeds up job seeker search, filtering, and pagination (`LIMIT`/`OFFSET`).
- `recruiter_profiles(company_name)`: Speeds up filtering jobs by company name.
- `applications(candidate_id, applied_at DESC)` and `applications(job_id, status)`: Speeds up candidate application tracking and recruiter applicant dashboards.
