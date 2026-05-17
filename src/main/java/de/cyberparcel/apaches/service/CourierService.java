package de.cyberparcel.apaches.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import de.cyberparcel.apaches.dto.LockerAssignmentResponse;
import de.cyberparcel.apaches.dto.OrderRequest;
import de.cyberparcel.apaches.entity.Locker;
import de.cyberparcel.apaches.exceptions.NotFoundException;

@Service
public class CourierService {
    private static final org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(CourierService.class);
    private final LockerService lockerService;
    private final ApacheService apacheService;

    public CourierService(LockerService lockerService, ApacheService apacheService) {
        this.lockerService = lockerService;
        this.apacheService = apacheService;
    }

    public void reserveLockers(String id) {
        // TODO: implement
    }

    public List<LockerAssignmentResponse> forceOpenLockers(String id, OrderRequest orderRequest) {
        logger.info("Force opening lockers for apache {} and order {}", id, orderRequest.orderId());
        
        List<Locker> lockers = lockerService.getLockersForOrder(id, orderRequest.orderId());
        
        if (lockers == null || lockers.isEmpty()) {
            throw new NotFoundException("No lockers found for order " + orderRequest.orderId() + " in apache " + id);
        }
        
        lockerService.openLockers(lockers);

        return lockers.stream()
                .map(locker -> new LockerAssignmentResponse(locker.packageId(), locker.index()))
                .collect(Collectors.toList());
    }

    public void reportIssue(String id) {
        // TODO: implement
    }

    public void declareOrderDelivered(String id) {
        // TODO: implement
    }
}