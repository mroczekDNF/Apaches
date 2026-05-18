package de.cyberparcel.apaches.repository;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import de.cyberparcel.apaches.entity.Order;
import de.cyberparcel.apaches.entity.OrderStatus;
import de.cyberparcel.apaches.model.OrderType;

@Repository
/**
 * Repository for persisting Order entities using JdbcTemplate.
 */
public class OrderRepository {
    private static final Logger logger = LoggerFactory.getLogger(OrderRepository.class);
    private final JdbcTemplate jdbcTemplate;

    public OrderRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void save(Order order) {
        logger.info("Saving order {}to the database", order);
        jdbcTemplate.update(
                "INSERT INTO orders (id, type, status, deadline, secret_code) VALUES (?, ?, ?, ?, ?)",
                order.id(), order.type().name(), order.status().name(),
                order.deadline() != null ? order.deadline().toOffsetDateTime() : null, order.secretCode());
    }

    // Written with LLM assistance
    public Order findById(String orderId) {
        return jdbcTemplate.queryForObject(
                "SELECT id, type, status, deadline, secret_code FROM orders WHERE id = ?",
                (rs, rowNum) -> new Order(
                        rs.getString("id"),
                        OrderType.valueOf(rs.getString("type")),
                        OrderStatus.valueOf(rs.getString("status")),
                        rs.getString("deadline") != null
                                ? rs.getObject("deadline", OffsetDateTime.class).toZonedDateTime()
                                : null,
                        rs.getString("secret_code")),
                orderId);
    }

    // Written with LLM assistance
    public boolean existsById(String orderId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM orders WHERE id = ?",
                Integer.class,
                orderId);
        return count != null && count > 0;
    }

    public void updateStatus(String orderId, OrderStatus status) {
        logger.info("Updating status of order with id {} to {}", orderId, status);
        jdbcTemplate.update(
                "UPDATE orders SET status = ? WHERE id = ?",
                status.name(), orderId);
    }
    
    public void updateDeadline(String orderId, ZonedDateTime deadline) {
        logger.info("Updating deadline of order with id {} to {}", orderId, deadline);
        jdbcTemplate.update(
                "UPDATE orders SET deadline = ? WHERE id = ?",
                deadline != null ? deadline.toOffsetDateTime() : null, orderId);
    }
    
    public void deleteById(String orderId) {
        logger.info("Deleting order with id {} from the database", orderId);
        jdbcTemplate.update(
                "DELETE FROM orders WHERE id = ?",
                orderId);
    }
}
