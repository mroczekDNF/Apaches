package de.cyberparcel.apaches.service;

import java.time.ZonedDateTime;

import org.springframework.stereotype.Service;

import de.cyberparcel.apaches.entity.Order;
import de.cyberparcel.apaches.entity.OrderStatus;
import de.cyberparcel.apaches.model.OrderType;
import de.cyberparcel.apaches.repository.OrderRepository;

@Service
public class OrderService {
    private final static org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(OrderService.class);   
    private final OrderRepository orderRepository;

    public OrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public void addOrder(String orderId, OrderType type, ZonedDateTime deadline, String secretCode) {
        if (orderId == null || type == null || secretCode == null) {
            throw new IllegalArgumentException("Order ID, type, and secret code must not be null");
        }
        if (orderId.isEmpty()) {
            throw new IllegalArgumentException("Order ID must not be empty");
        }
        if (secretCode.isEmpty()) {
            throw new IllegalArgumentException("Secret code must not be empty");
        }
        orderRepository.save(new Order(orderId, type, OrderStatus.GOING_TO_APACHE, deadline, secretCode));
    }

    public Order getOrder(String orderId) {
        return orderRepository.findById(orderId);
    }

    public boolean orderExists(String orderId) {
        return orderRepository.existsById(orderId);
    }
    
}
