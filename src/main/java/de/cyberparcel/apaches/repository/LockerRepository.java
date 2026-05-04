package de.cyberparcel.apaches.repository;

import java.beans.Transient;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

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
    @Transactional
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
}

