package de.cyberparcel.apaches.repository;

import java.sql.ResultSet;
import java.time.ZonedDateTime;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Repository;

import de.cyberparcel.apaches.entity.ApacheIssue;

@Repository
public class IssueRepository {

    private final JdbcTemplate jdbcTemplate;

    public IssueRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @NonNull
    private final RowMapper<ApacheIssue> apacheIssueRowMapper = (rs, rowNum) -> {
        return new ApacheIssue(
                rs.getString("id"),
                rs.getString("apache_id"),
                rs.getString("description"),
                rs.getObject("reported_at", ZonedDateTime.class));
    };

    /**
     * Save a new issue report for an Apache parcel locker
     * 
     * @param issue ApacheIssue entity containing issue details
     * @return the ID of the saved issue
     */
    public String save(ApacheIssue issue) {
        String insertIssueSql = """
                INSERT INTO apache_issues (id, apache_id, description, reported_at)
                VALUES (?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                insertIssueSql,
                issue.id(),
                issue.apacheId(),
                issue.description(),
                issue.reportedAt() != null ? issue.reportedAt().toOffsetDateTime() : null);

        return issue.id();
    }

    /**
     * Find an issue by its ID
     * 
     * @param issueId the ID of the issue to find
     * @return the ApacheIssue entity
     */
    public ApacheIssue findById(String issueId) {
        String sql = "SELECT * FROM apache_issues WHERE id = ?";
        return jdbcTemplate.queryForObject(sql, apacheIssueRowMapper, issueId);
    }

    /**
     * Find all issues reported for a specific Apache parcel locker
     * 
     * @param apacheId the ID of the Apache parcel locker
     * @return list of ApacheIssue entities for the specified Apache
     */
    public List<ApacheIssue> findByApacheId(String apacheId) {
        String sql = "SELECT * FROM apache_issues WHERE apache_id = ? ORDER BY reported_at DESC";
        return jdbcTemplate.query(sql, apacheIssueRowMapper, apacheId);
    }

    /**
     * Find all issues in the system
     * 
     * @return list of all ApacheIssue entities ordered by report date (newest first)
     */
    public List<ApacheIssue> findAll() {
        String sql = "SELECT * FROM apache_issues ORDER BY reported_at DESC";
        return jdbcTemplate.query(sql, apacheIssueRowMapper);
    }

    /**
     * Check if an issue with the given ID exists
     * 
     * @param issueId the ID of the issue to check
     * @return true if the issue exists, false otherwise
     */
    public boolean existsById(String issueId) {
        String sql = "SELECT COUNT(*) FROM apache_issues WHERE id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, issueId);
        return count != null && count > 0;
    }

    /**
     * Delete an issue by its ID
     * 
     * @param issueId the ID of the issue to delete
     */
    public void deleteById(String issueId) {
        String sql = "DELETE FROM apache_issues WHERE id = ?";
        jdbcTemplate.update(sql, issueId);
    }

    /**
     * Delete all issues for a specific Apache parcel locker
     * 
     * @param apacheId the ID of the Apache parcel locker
     */
    public void deleteByApacheId(String apacheId) {
        String sql = "DELETE FROM apache_issues WHERE apache_id = ?";
        jdbcTemplate.update(sql, apacheId);
    }

    /**
     * Count the number of issues for a specific Apache parcel locker
     * 
     * @param apacheId the ID of the Apache parcel locker
     * @return the number of issues reported for the Apache
     */
    public int countByApacheId(String apacheId) {
        String sql = "SELECT COUNT(*) FROM apache_issues WHERE apache_id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, apacheId);
        return count != null ? count : 0;
    }
}