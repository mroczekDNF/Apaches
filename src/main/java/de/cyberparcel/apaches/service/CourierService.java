package de.cyberparcel.apaches.service;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import de.cyberparcel.apaches.dto.DeliveryRequest;
import de.cyberparcel.apaches.dto.IssueResponse;
import de.cyberparcel.apaches.dto.LockerAssignmentResponse;
import de.cyberparcel.apaches.dto.OrderDeadlinesResponse;
import de.cyberparcel.apaches.dto.OrderRequest;
import de.cyberparcel.apaches.entity.ApacheIssue;
import de.cyberparcel.apaches.entity.Locker;
import de.cyberparcel.apaches.exceptions.NotFoundException;
import de.cyberparcel.apaches.repository.IssueRepository;

@Service
public class CourierService {
    private static final org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(CourierService.class);
    private final LockerService lockerService;
    private final ApacheService apacheService;
    private final IssueRepository issueRepository;
    private final ClockService clockService;

    public CourierService(LockerService lockerService, ApacheService apacheService,
                         IssueRepository issueRepository, ClockService clockService) {
        this.lockerService = lockerService;
        this.apacheService = apacheService;
        this.issueRepository = issueRepository;
        this.clockService = clockService;
    }

    public List<LockerAssignmentResponse> requestLockers(String id, DeliveryRequest deliveryRequest) {
        logger.info("Requesting lockers for apache {} and order {}", id, deliveryRequest.orderId());
        // TODO: implement - reserve lockers for packages and return assignments
        throw new UnsupportedOperationException("Not yet implemented");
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

    public OrderDeadlinesResponse declareOrderDelivered(String id, OrderRequest orderRequest) {
        logger.info("Declaring order {} as delivered for apache {}", orderRequest.orderId(), id);
        // TODO: implement - create secret code, set deadlines


        


        throw new UnsupportedOperationException("Not yet implemented");
    }

    public void reportIssue(String id, IssueResponse issueRequest) {
        logger.info("Reporting issue for apache {}: {}", id, issueRequest.description());
        
        apacheService.findApache(id);
        
        String issueId = UUID.randomUUID().toString();
        
        ZonedDateTime reportedAt = ZonedDateTime.now(clockService);
        
        ApacheIssue issue = new ApacheIssue(
            issueId,
            id,
            issueRequest.description(),
            reportedAt
        );
        
        issueRepository.save(issue);
        logger.info("Issue {} successfully reported for apache {}", issueId, id);
    }
}