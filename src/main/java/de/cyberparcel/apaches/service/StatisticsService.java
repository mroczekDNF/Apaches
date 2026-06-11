package de.cyberparcel.apaches.service;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import de.cyberparcel.apaches.model.Statistics;
import de.cyberparcel.apaches.model.HourlyRequestStatistics;

@Service
public class StatisticsService {
    private static final Logger logger = LoggerFactory.getLogger(StatisticsService.class);
    private final JdbcTemplate jdbcTemplate;

    public StatisticsService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Statistics getStats() {
        logger.info("Fetching statistics for today");

        Statistics stats = calculateStats();
        storeSnapshot(stats);

        return stats;
    }

    public Statistics getStatsByDate(LocalDate date) {
        logger.info("Fetching statistics for date: {}", date);

        Statistics stats = jdbcTemplate.queryForObject(
                "SELECT total_orders, completed_orders, completion_rate, available_lockers, total_lockers, locker_availability, total_packages, pending_packages, returned_packages FROM daily_statistics WHERE snapshot_date = ?",
                (rs, rowNum) -> new Statistics(
                        rs.getLong("total_orders"),
                        rs.getLong("completed_orders"),
                        rs.getDouble("completion_rate"),
                        rs.getLong("available_lockers"),
                        rs.getLong("total_lockers"),
                        rs.getDouble("locker_availability"),
                        rs.getLong("total_packages"),
                        rs.getLong("pending_packages"),
                        rs.getLong("returned_packages")),
                Date.valueOf(date));

        return stats;
    }

    public void incrementSuccessfulRequests() {
        logger.debug("Incrementing successful requests count for current hour");
        LocalDateTime currentHour = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.HOURS);

        jdbcTemplate.update(
                """
                        INSERT INTO hourly_request_statistics (snapshot_timestamp, successful_requests, failed_requests)
                        VALUES (?, 1, 0)
                        ON CONFLICT (snapshot_timestamp)
                        DO UPDATE SET successful_requests = hourly_request_statistics.successful_requests + 1
                        """,
                Timestamp.valueOf(currentHour));
    }

    public void incrementFailedRequests() {
        logger.debug("Incrementing failed requests count for current hour");
        LocalDateTime currentHour = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.HOURS);

        jdbcTemplate.update(
                """
                        INSERT INTO hourly_request_statistics (snapshot_timestamp, successful_requests, failed_requests)
                        VALUES (?, 0, 1)
                        ON CONFLICT (snapshot_timestamp)
                        DO UPDATE SET failed_requests = hourly_request_statistics.failed_requests + 1
                        """,
                Timestamp.valueOf(currentHour));
    }

    public Optional<HourlyRequestStatistics> getHourlyRequestStatistics(LocalDateTime dateTime) {
        logger.info("Fetching hourly request statistics for timestamp: {}", dateTime);
        LocalDateTime targetHour = dateTime.truncatedTo(ChronoUnit.HOURS);

        try {
            HourlyRequestStatistics stats = jdbcTemplate.queryForObject(
                    """
                            SELECT snapshot_timestamp, successful_requests, failed_requests, total_requests, success_rate
                            FROM hourly_request_statistics
                            WHERE snapshot_timestamp = ?
                            """,
                    (rs, rowNum) -> new HourlyRequestStatistics(
                            rs.getTimestamp("snapshot_timestamp").toLocalDateTime(),
                            rs.getLong("successful_requests"),
                            rs.getLong("failed_requests"),
                            rs.getLong("total_requests"),
                            rs.getDouble("success_rate")),
                    Timestamp.valueOf(targetHour));
            return Optional.ofNullable(stats);
        } catch (EmptyResultDataAccessException e) {
            logger.info("No hourly request statistics found for timestamp: {}", targetHour);
            return Optional.empty();
        }
    }

    @Scheduled(cron = "0 0 1 * * *")
    public void collectDailyStatistics() {
        logger.info("Collecting daily statistics at 01:00");

        Statistics stats = calculateStats();
        storeSnapshot(stats);

        logger.info("Daily statistics collected and stored");
    }

    private Statistics calculateStats() {
        long totalOrders = getTotalOrders();
        long completedOrders = getCompletedOrders();
        long availableLockers = getAvailableLockers();
        long totalLockers = getTotalLockers();
        long totalPackages = getTotalPackages();
        long pendingPackages = getPendingPackages();
        long returnedPackages = getReturnedPackages();

        double completionRate = totalOrders > 0
                ? (completedOrders * 100.0) / totalOrders
                : 0.0;

        double lockerAvailability = totalLockers > 0
                ? (availableLockers * 100.0) / totalLockers
                : 0.0;

        return new Statistics(
                totalOrders,
                completedOrders,
                completionRate,
                availableLockers,
                totalLockers,
                lockerAvailability,
                totalPackages,
                pendingPackages,
                returnedPackages);
    }

    private void storeSnapshot(Statistics stats) {
        logger.info("Storing statistics snapshot for today");

        jdbcTemplate.update(
                """
                        INSERT INTO daily_statistics
                        (snapshot_date, total_orders, completed_orders, completion_rate, available_lockers, total_lockers, locker_availability, total_packages, pending_packages, returned_packages)
                        VALUES (CURRENT_DATE, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        ON CONFLICT (snapshot_date) DO UPDATE SET
                            total_orders = ?,
                            completed_orders = ?,
                            completion_rate = ?,
                            available_lockers = ?,
                            total_lockers = ?,
                            locker_availability = ?,
                            total_packages = ?,
                            pending_packages = ?,
                            returned_packages = ?
                        """,
                stats.totalOrders(),
                stats.completedOrders(),
                BigDecimal.valueOf(stats.completionRate()),
                stats.availableLockers(),
                stats.totalLockers(),
                BigDecimal.valueOf(stats.lockerAvailability()),
                stats.totalPackages(),
                stats.pendingPackages(),
                stats.returnedPackages(),
                stats.totalOrders(),
                stats.completedOrders(),
                BigDecimal.valueOf(stats.completionRate()),
                stats.availableLockers(),
                stats.totalLockers(),
                BigDecimal.valueOf(stats.lockerAvailability()),
                stats.totalPackages(),
                stats.pendingPackages(),
                stats.returnedPackages());
    }

    private long getTotalOrders() {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM orders",
                Long.class);
        return count != null ? count : 0;
    }

    private long getCompletedOrders() {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM orders WHERE status = 'PICKED_UP' OR status = 'RETURNED'",
                Long.class);
        return count != null ? count : 0;
    }

    private long getAvailableLockers() {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM lockers WHERE package_id IS NULL",
                Long.class);
        return count != null ? count : 0;
    }

    private long getTotalLockers() {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM lockers",
                Long.class);
        return count != null ? count : 0;
    }

    private long getTotalPackages() {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM packages",
                Long.class);
        return count != null ? count : 0;
    }

    private long getPendingPackages() {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM packages p JOIN orders o ON p.order_id = o.id WHERE o.status NOT IN ('PICKED_UP', 'RETURNED')",
                Long.class);
        return count != null ? count : 0;
    }

    private long getReturnedPackages() {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM packages p JOIN orders o ON p.order_id = o.id WHERE o.status = 'RETURNED'",
                Long.class);
        return count != null ? count : 0;
    }
}