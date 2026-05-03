package de.cyberparcel.apaches.service;

import java.time.ZonedDateTime;

import org.springframework.stereotype.Service;

import de.cyberparcel.apaches.entity.Locker;
import de.cyberparcel.apaches.entity.Order;
import de.cyberparcel.apaches.entity.OrderStatus;
import de.cyberparcel.apaches.model.OrderType;
import de.cyberparcel.apaches.repository.OrderRepository;

@Service
public class OrderService {

    private final OrderRepository orderRepository;

    public OrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public void addOrder(String orderId, OrderType type, Locker[] lockers, ZonedDateTime deadline) {
        orderRepository.save(new Order(orderId, type, OrderStatus.GOING_TO_APACHE, deadline));
    }

    public Order getOrder(String orderId) {
        return orderRepository.findById(orderId);
    }

    public boolean orderExists(String orderId) {
        return orderRepository.existsById(orderId);
    }
}
