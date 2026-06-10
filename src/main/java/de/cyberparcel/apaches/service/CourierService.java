package de.cyberparcel.apaches.service;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.cyberparcel.apaches.config.OrderConstants;
import de.cyberparcel.apaches.dto.DeliveryRequest;
import de.cyberparcel.apaches.dto.IssueResponse;
import de.cyberparcel.apaches.dto.LockerAssignmentResponse;
import de.cyberparcel.apaches.dto.OrderDeadlinesResponse;
import de.cyberparcel.apaches.dto.OrderRequest;
import de.cyberparcel.apaches.dto.PackageRequest;
import de.cyberparcel.apaches.entity.Apache;
import de.cyberparcel.apaches.entity.ApacheIssue;
import de.cyberparcel.apaches.entity.Locker;
import de.cyberparcel.apaches.entity.Order;
import de.cyberparcel.apaches.entity.OrderStatus;
import de.cyberparcel.apaches.entity.Package;
import de.cyberparcel.apaches.exceptions.ConflictException;
import de.cyberparcel.apaches.exceptions.NotFoundException;
import de.cyberparcel.apaches.model.CreateLockersReservation;
import de.cyberparcel.apaches.model.OrderType;
import de.cyberparcel.apaches.repository.IssueRepository;

@Service
public class CourierService {
    private static final org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(CourierService.class);
    private static final String PARCEL_RETURN_REASON_NOT_COLLECTED = "NOT_COLLECTED";
    private final LockerService lockerService;
    private final ApacheService apacheService;
    private final IssueRepository issueRepository;
    private final ClockService clockService;
    private final OrderService orderService;
    private final PackageService packageService;
    private final UserService userService;
    private final ServiceNotification serviceNotification;

    public CourierService(LockerService lockerService, ApacheService apacheService,
                         IssueRepository issueRepository, ClockService clockService,
                         OrderService orderService, PackageService packageService,
                         UserService userService, ServiceNotification serviceNotification) {
        this.lockerService = lockerService;
        this.apacheService = apacheService;
        this.issueRepository = issueRepository;
        this.clockService = clockService;
        this.orderService = orderService;
        this.packageService = packageService;
        this.userService = userService;
        this.serviceNotification = serviceNotification;
    }

    @Transactional
    public List<LockerAssignmentResponse> requestLockers(String id, DeliveryRequest deliveryRequest) {
        logger.info("Requesting lockers for apache {} and order {}", id, deliveryRequest.orderId());
        
        Apache apache = apacheService.findById(id);
        
        if (orderService.orderExists(deliveryRequest.orderId())) {
            throw new ConflictException("Order with id " + deliveryRequest.orderId() + " already exists");
        }
        
        List<PackageRequest> packages = deliveryRequest.packages();
        
        CreateLockersReservation clr = new CreateLockersReservation(
            packages.size(),
            deliveryRequest.orderId(),
            packages.stream().map(PackageRequest::packageId).toArray(String[]::new),
            packages.stream().mapToInt(pkg -> pkg.dimensions().widthMm()).toArray(),
            packages.stream().mapToInt(pkg -> pkg.dimensions().heightMm()).toArray(),
            packages.stream().mapToInt(pkg -> pkg.dimensions().depthMm()).toArray()
        );
        
        Locker[] lockers = lockerService.reserveLockers(clr, apache.lockers());
        
        String secretCode = userService.generateSecretCode();
        
        logger.info("Creating INCOMING order with ID: {}, secretCode: {}", deliveryRequest.orderId(), secretCode);
        orderService.addOrder(deliveryRequest.orderId(), OrderType.INCOMING, null, secretCode);
        
        logger.info("Adding packages {} to the database for order {}", clr.packageId(), deliveryRequest.orderId());
        List<Package> packagesToAdd = IntStream.range(0, clr.count())
            .mapToObj(i -> new Package(clr.packageId()[i], deliveryRequest.orderId()))
            .toList();
        packageService.addPackages(packagesToAdd);
        
        logger.info("Assigning packages {} to lockers {} for order {} in apache {}",
            clr.packageId(),
            IntStream.range(0, clr.count()).mapToObj(i -> lockers[i].index()).toArray(),
            deliveryRequest.orderId(),
            id);
        int[] lockerIndices = IntStream.range(0, clr.count())
            .map(i -> lockers[i].index())
            .toArray();
        lockerService.updatePackageIds(id, lockerIndices, clr.packageId());
        
        List<Locker> lockersList = List.of(lockers);
        lockerService.openLockers(lockersList);
        
        return IntStream.range(0, clr.count())
            .mapToObj(i -> new LockerAssignmentResponse(clr.packageId()[i], lockers[i].index()))
            .collect(Collectors.toList());
    }
    

    @Transactional
    public List<LockerAssignmentResponse> forceOpenLockers(String id, OrderRequest orderRequest) {
        logger.info("Force opening lockers for apache {} and order {}", id, orderRequest.orderId());

        apacheService.findById(id);

        if (!orderService.orderExists(orderRequest.orderId())) {
            throw new NotFoundException("Order with id " + orderRequest.orderId() + " does not exist");
        }

        List<Locker> lockers = lockerService.getLockersForOrder(id, orderRequest.orderId());

        if (lockers == null || lockers.isEmpty()) {
            throw new NotFoundException("No lockers found for order " + orderRequest.orderId() + " in apache " + id);
        }

        Order order = orderService.getOrder(orderRequest.orderId());
        if (order.type() == OrderType.INCOMING && order.status() == OrderStatus.WAITING_IN_APACHE) {
            orderService.setOrderStatus(orderRequest.orderId(), OrderStatus.WAITING_TO_BE_RETURNED_TO_SENDER);
            logger.info("Marking incoming order {} as waiting to be returned to sender", orderRequest.orderId());

            try {
                serviceNotification.notifyParcelReturned(
                        id, orderRequest.orderId(), PARCEL_RETURN_REASON_NOT_COLLECTED);
            } catch (RuntimeException ex) {
                logger.error("Failed to send PARCEL_RETURNED for order {}", orderRequest.orderId(), ex);
            }
        }

        lockerService.openLockers(lockers);

        return lockers.stream()
                .map(locker -> new LockerAssignmentResponse(locker.packageId(), locker.index()))
                .collect(Collectors.toList());
    }

    @Transactional
    public OrderDeadlinesResponse declareOrderDelivered(String id, OrderRequest orderRequest) {
        logger.info("Declaring order {} as delivered for apache {}", orderRequest.orderId(), id);
        
        apacheService.findById(id);
        
        if (!orderService.orderExists(orderRequest.orderId())) {
            throw new NotFoundException("Order with id " + orderRequest.orderId() + " does not exist");
        }
        
        Order order = orderService.getOrder(orderRequest.orderId());
        
        if (order.type() != OrderType.INCOMING) {
            throw new ConflictException("Order with id " + orderRequest.orderId() + " is not an incoming order");
        }
        
        if (order.status() != OrderStatus.GOING_TO_APACHE) {
            throw new ConflictException("Order with id " + orderRequest.orderId() + " is not going to apache");
        }
        
        ZonedDateTime deadline = ZonedDateTime.now(clockService).plusDays(OrderConstants.INCOMING_DEADLINE_SHIFT_DAYS);
        
        orderService.setOrderDeadline(orderRequest.orderId(), deadline);
        orderService.setOrderStatus(orderRequest.orderId(), OrderStatus.WAITING_IN_APACHE);

        logger.info("Order {} declared as delivered with deadline {}", orderRequest.orderId(), deadline);

        try {
            serviceNotification.notifyParcelReady(id, orderRequest.orderId());
        } catch (RuntimeException ex) {
            logger.error("Failed to send PARCEL_READY for order {}", orderRequest.orderId(), ex);
        }

        return new OrderDeadlinesResponse(deadline);
    }

    public void reportIssue(String id, IssueResponse issueRequest) {
        logger.info("Reporting issue for apache {}: {}", id, issueRequest.description());
        
        apacheService.findById(id);
        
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