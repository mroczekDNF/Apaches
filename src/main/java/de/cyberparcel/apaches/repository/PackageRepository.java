package de.cyberparcel.apaches.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import de.cyberparcel.apaches.entity.Package;
import de.cyberparcel.apaches.exceptions.ConflictException;

@Repository
public class PackageRepository {
    private static final Logger logger = LoggerFactory.getLogger(PackageRepository.class);
    private final JdbcTemplate jdbcTemplate;

    public PackageRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean existsById(String id) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM packages WHERE id = ?", Integer.class, id);
        return count != null && count > 0;
    }

    /**
     * Saves a package to the database. If the package already exists, ConflictException is thrown.
     *
     * @param p Package to save.
     */
    @Transactional
    public void save(Package p) {
        logger.info("Saving package with ID = {} and order ID = {} to the database", p.id(), p.orderId());
        if (existsById(p.id())) {
            logger.warn("Package with ID {} already exists in the database", p.id());
            throw new ConflictException("Package with ID " + p.id() + " already exists");
        }
        jdbcTemplate.update("INSERT INTO packages (id, order_id) VALUES (?, ?)", p.id(), p.orderId());
    }
}
