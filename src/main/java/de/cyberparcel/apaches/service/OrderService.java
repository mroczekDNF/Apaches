package de.cyberparcel.apaches.service;

import java.time.ZonedDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.cyberparcel.apaches.entity.Locker;
import de.cyberparcel.apaches.entity.Order;
import de.cyberparcel.apaches.entity.OrderStatus;
import de.cyberparcel.apaches.model.OrderType;
import de.cyberparcel.apaches.repository.OrderRepository;

@Service
public class OrderService {
    private final static org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(OrderService.class);   
    private final OrderRepository orderRepository;
    private final LockerService lockerService;

    public OrderService(OrderRepository orderRepository, LockerService lockerService) {
        this.orderRepository = orderRepository;
        this.lockerService = lockerService;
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

    public void unassignPackagesFromLockers(List<Locker> lockers) {
        for (Locker locker : lockers) {
            lockerService.updatePackageId(locker.apacheId(), locker.index(), null);
        }
    }

    public void setOrderStatus(String orderId, OrderStatus status) {
        orderRepository.updateStatus(orderId, status);
    }

    public void setOrderDeadline(String orderId, ZonedDateTime deadline) {
        orderRepository.updateDeadline(orderId, deadline);
    }

    public void deleteOrder(String orderId) {
        orderRepository.deleteById(orderId);
    }
}
