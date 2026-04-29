package de.cyberparcel.apaches.repository;

import java.time.ZonedDateTime;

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

    private final JdbcTemplate jdbcTemplate;

    public OrderRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public void save(Order order) {
        jdbcTemplate.update(
                "INSERT INTO orders (id, type, status, pickup_deadline) VALUES (?, ?, ?, ?)",
                order.id(), order.type().name(), order.status().name(), order.pickupDeadline());
    }

    // Written with LLM assistance
    public Order findById(String orderId) {
        return jdbcTemplate.queryForObject(
                "SELECT id, type, status, pickup_deadline FROM orders WHERE id = ?",
                (rs, rowNum) -> new Order(
                        rs.getString("id"),
                        OrderType.valueOf(rs.getString("type")),
                        OrderStatus.valueOf(rs.getString("status")),
                        ZonedDateTime.parse(rs.getString("pickup_deadline"))),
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
}
