package de.cyberparcel.apaches.repository;

import java.beans.Transient;
import java.util.List;
import java.util.stream.IntStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import de.cyberparcel.apaches.entity.Accessibility;
import de.cyberparcel.apaches.entity.Locker;
import de.cyberparcel.apaches.entity.Package;

@Repository
public class LockerRepository {
    private static final Logger logger = LoggerFactory.getLogger(LockerRepository.class);
    private final JdbcTemplate jdbcTemplate;

    public LockerRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Saves a list of lockers to the database.
     *
     * @param lockers the list of Locker objects to be persisted
     */
    public void save(List<Locker> lockers) {
        String insertLockersSql = """
                INSERT INTO lockers (apache_id, indx, width_mm, height_mm, depth_mm, accessibility, package_id)
                VALUES (?, ?, ?, ?, ?, ?, NULL)
                """;

        for (Locker locker : lockers) {
            jdbcTemplate.update(
                    insertLockersSql,
                    locker.apacheId(),
                    locker.index(),
                    locker.widthMm(),
                    locker.heightMm(),
                    locker.depthMm(),
                    locker.accessibility().name());
        }
    }

    /**
     * Updates the package ID for a specific locker.
     *
     * @param apacheId the Apache ID of the locker
     * @param lockerIndex the index of the locker
     * @param packageId the package ID to set for the locker
     */
    public void updatePackageId(String apacheId, int lockerIndex, String packageId) {
        logger.info("Updating locker with Apache ID: {} and index: {} to set package ID: {}", apacheId, lockerIndex, packageId);
        String updateLockerSql = """
                UPDATE lockers
                SET package_id = ?
                WHERE apache_id = ? AND indx = ?
                """;

        jdbcTemplate.update(updateLockerSql, packageId, apacheId, lockerIndex);
    }

    /**
     * Updates package IDs for multiple lockers in a batch operation.
     *
     * @param apacheId the Apache ID
     * @param lockerIndices array of locker indices
     * @param packageIds array of package IDs corresponding to each locker
     */
    public void updatePackageIds(String apacheId, int[] lockerIndices, String[] packageIds) {
        logger.info("Batch updating {} lockers with Apache ID: {}", lockerIndices.length, apacheId);
        String updateLockerSql = """
                UPDATE lockers
                SET package_id = ?
                WHERE apache_id = ? AND indx = ?
                """;

        List<Object[]> batchArgs = IntStream.range(0, packageIds.length)
            .mapToObj(i -> new Object[]{packageIds[i], apacheId, lockerIndices[i]})
            .toList();
        
        jdbcTemplate.batchUpdate(updateLockerSql, batchArgs);
    }

    public List<Locker> getLockersForOrder(String apacheId, String orderId) {
        logger.info("Getting lockers for order {} in apache {}", orderId, apacheId);
        String getLockersSql = """
                SELECT *
                FROM lockers
                WHERE apache_id = ? AND package_id IN (
                    SELECT p.id
                    FROM packages p
                    WHERE p.order_id = ?
                )
                """;

        return jdbcTemplate.query(
                getLockersSql,
                (rs, rowNum) -> new Locker(
                        rs.getString("apache_id"),
                        rs.getInt("indx"),
                        rs.getInt("width_mm"),
                        rs.getInt("height_mm"),
                        rs.getInt("depth_mm"),
                        Accessibility.valueOf(rs.getString("accessibility")),
                        rs.getString("package_id")
                ),
                apacheId,
                orderId
        );
    }
}

