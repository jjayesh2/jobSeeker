package com.jobconnect.dao;

import com.jobconnect.config.DataSourceConfig;
import com.jobconnect.exception.DataAccessException;
import com.jobconnect.model.EmploymentType;
import com.jobconnect.model.Job;
import com.jobconnect.model.JobSearchCriteria;
import com.jobconnect.model.JobStatus;
import com.jobconnect.model.PagedResult;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Data Access Object for querying published jobs with search filters and pagination.
 */
public class JobDao {

    private static final Logger LOGGER = Logger.getLogger(JobDao.class.getName());

    private static final String BASE_SELECT =
            "SELECT j.id, j.recruiter_id, j.title, j.description, j.location, "
            + "j.salary_min, j.salary_max, j.employment_type, j.status, j.created_at, "
            + "rp.company_name, rp.company_website, rp.company_location, rp.company_description "
            + "FROM jobs j "
            + "INNER JOIN recruiter_profiles rp ON j.recruiter_id = rp.user_id ";

    private static final String BASE_COUNT =
            "SELECT COUNT(*) AS total_count "
            + "FROM jobs j "
            + "INNER JOIN recruiter_profiles rp ON j.recruiter_id = rp.user_id ";

    private static final String SQL_FIND_PUBLISHED_BY_ID =
            BASE_SELECT + "WHERE j.id = ? AND j.status = 'PUBLISHED' LIMIT 1";

    private static final String SQL_FIND_LATEST_PUBLISHED =
            BASE_SELECT + "WHERE j.status = 'PUBLISHED' ORDER BY j.created_at DESC, j.id DESC LIMIT ?";

    public PagedResult<Job> searchPublishedJobs(JobSearchCriteria criteria) {
        StringBuilder whereClause = new StringBuilder("WHERE j.status = 'PUBLISHED' ");
        List<Object> params = new ArrayList<>();

        if (isPresent(criteria.getTitle())) {
            whereClause.append("AND j.title LIKE ? ");
            params.add("%" + criteria.getTitle().trim() + "%");
        }
        if (isPresent(criteria.getCompany())) {
            whereClause.append("AND rp.company_name LIKE ? ");
            params.add("%" + criteria.getCompany().trim() + "%");
        }
        if (isPresent(criteria.getLocation())) {
            whereClause.append("AND j.location LIKE ? ");
            params.add("%" + criteria.getLocation().trim() + "%");
        }
        if (criteria.getSalaryMin() != null) {
            whereClause.append("AND (j.salary_max IS NOT NULL AND j.salary_max >= ?) ");
            params.add(criteria.getSalaryMin());
        }
        if (criteria.getSalaryMax() != null) {
            whereClause.append("AND (j.salary_min IS NOT NULL AND j.salary_min <= ?) ");
            params.add(criteria.getSalaryMax());
        }
        if (criteria.getEmploymentType() != null) {
            whereClause.append("AND j.employment_type = ? ");
            params.add(criteria.getEmploymentType().name());
        }

        String countSql = BASE_COUNT + whereClause;
        String querySql = BASE_SELECT + whereClause + "ORDER BY j.created_at DESC, j.id DESC LIMIT ? OFFSET ?";

        try (Connection conn = DataSourceConfig.getConnection()) {
            long totalItems = 0;
            try (PreparedStatement countPs = conn.prepareStatement(countSql)) {
                bindParameters(countPs, params);
                try (ResultSet rs = countPs.executeQuery()) {
                    if (rs.next()) {
                        totalItems = rs.getLong("total_count");
                    }
                }
            }

            List<Job> jobs = new ArrayList<>();
            try (PreparedStatement queryPs = conn.prepareStatement(querySql)) {
                int idx = bindParameters(queryPs, params);
                queryPs.setInt(idx++, criteria.getPageSize());
                queryPs.setInt(idx, criteria.getOffset());
                try (ResultSet rs = queryPs.executeQuery()) {
                    while (rs.next()) {
                        jobs.add(mapRow(rs));
                    }
                }
            }

            return new PagedResult<>(jobs, criteria.getPage(), criteria.getPageSize(), totalItems);
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed searching published jobs.", ex);
            throw new DataAccessException("Unable to search jobs right now.", ex);
        }
    }

    public Optional<Job> findPublishedById(long jobId) {
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_PUBLISHED_BY_ID)) {
            ps.setLong(1, jobId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed loading job details.", ex);
            throw new DataAccessException("Unable to load job details right now.", ex);
        }
    }

    public List<Job> findLatestPublished(int limit) {
        List<Job> jobs = new ArrayList<>();
        try (Connection conn = DataSourceConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FIND_LATEST_PUBLISHED)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    jobs.add(mapRow(rs));
                }
            }
            return jobs;
        } catch (SQLException ex) {
            LOGGER.log(Level.SEVERE, "Failed loading latest jobs.", ex);
            throw new DataAccessException("Unable to load featured jobs right now.", ex);
        }
    }

    private int bindParameters(PreparedStatement ps, List<Object> params) throws SQLException {
        int index = 1;
        for (Object param : params) {
            if (param instanceof String str) {
                ps.setString(index++, str);
            } else if (param instanceof BigDecimal dec) {
                ps.setBigDecimal(index++, dec);
            } else {
                ps.setObject(index++, param);
            }
        }
        return index;
    }

    private boolean isPresent(String s) {
        return s != null && !s.trim().isEmpty();
    }

    private Job mapRow(ResultSet rs) throws SQLException {
        Job job = new Job();
        job.setId(rs.getLong("id"));
        job.setRecruiterId(rs.getLong("recruiter_id"));
        job.setTitle(rs.getString("title"));
        job.setDescription(rs.getString("description"));
        job.setLocation(rs.getString("location"));
        job.setSalaryMin(rs.getBigDecimal("salary_min"));
        job.setSalaryMax(rs.getBigDecimal("salary_max"));
        job.setEmploymentType(EmploymentType.valueOf(rs.getString("employment_type")));
        job.setStatus(JobStatus.valueOf(rs.getString("status")));
        job.setCompanyName(rs.getString("company_name"));
        job.setCompanyWebsite(rs.getString("company_website"));
        job.setCompanyLocation(rs.getString("company_location"));
        job.setCompanyDescription(rs.getString("company_description"));

        Timestamp createdTs = rs.getTimestamp("created_at");
        if (createdTs != null) {
            job.setCreatedAt(createdTs.toInstant());
        }
        return job;
    }
}
