package de.cyberparcel.apaches.service;

import java.time.ZonedDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.cyberparcel.apaches.config.OrderConstants;
import de.cyberparcel.apaches.dto.DeliveryRequest;
import de.cyberparcel.apaches.dto.LockerAssignmentResponse;
import de.cyberparcel.apaches.dto.OrderDeadlinesResponse;
import de.cyberparcel.apaches.dto.OrderRequest;
import de.cyberparcel.apaches.dto.PackageRequest;
import de.cyberparcel.apaches.entity.Apache;
import de.cyberparcel.apaches.entity.Locker;
import de.cyberparcel.apaches.entity.Order;
import de.cyberparcel.apaches.entity.OrderStatus;
import de.cyberparcel.apaches.exceptions.ConflictException;
import de.cyberparcel.apaches.exceptions.NotFoundException;
import de.cyberparcel.apaches.model.CreateLockersReservation;
import de.cyberparcel.apaches.model.IncomingReservationResult;
import de.cyberparcel.apaches.model.LockersReservation;
import de.cyberparcel.apaches.model.OrderType;
import de.cyberparcel.apaches.entity.Package;

@Service
public class UserService {

    private static final Logger logger = LoggerFactory.getLogger(UserService.class);
    private final ApacheService apacheService;
    private final OrderService orderService;
    private final LockerService lockerService;
    private final PackageService packageService;
    private final CourierService courierService;
    private final ClockService clock;

    public UserService(ApacheService apacheService, OrderService orderService, LockerService lockerService,
            PackageService packageService, CourierService courierService, ClockService clock) {
        this.apacheService = apacheService;
        this.orderService = orderService;
        this.lockerService = lockerService;
        this.packageService = packageService;
        this.courierService = courierService;
        this.clock = clock;
    }

    /**
     * Provides a deadline for an INCOMING / OUTCOMING order.
     * 
     * @param type Type of the order.
     * @return Deadline.
     */
    public ZonedDateTime decideDeadline(OrderType type) {
        if (type == OrderType.INCOMING) {
            return ZonedDateTime.now(clock.getClock()).plusDays(OrderConstants.INCOMING_DEADLINE_SHIFT_DAYS);
        } else if (type == OrderType.OUTGOING) {
            return ZonedDateTime.now(clock.getClock()).plusDays(OrderConstants.OUTGOING_DEADLINE_SHIFT_DAYS);
        }

        return null;
    }

    /**
     * Generates a random 6-digit secret code.
     *
     * @return Secret code as a zero-padded string.
     */
    public String generateSecretCode() {
        return String.format("%06d", (int) (Math.random() * 1000000));
    }

    /**
     * Creates a reservation in the requested apache to fit the packages.
     * 
     * @param apacheId ID of the apache.
     * @param clr      Reservation request containing packages with their
     *                 dimensions and order id.
     * @param type     Either INCOMING or OUTGOING. Desides what deadlines are.
     * @throws NotFoundException   If the apache does not exist.
     * @throws ConflictException   If the packages cannot be placed inside of the
     *                             apache due to the lack of space.
     * @throws BadRequestExpection If the provided order already has a reservation
     *                             in this apache.
     * @return Reservation.
     */
    @Transactional
    public LockersReservation reserveLockers(String apacheId, CreateLockersReservation clr,
            OrderType type) {
        Apache apache = apacheService.findById(apacheId);

        if (orderService.orderExists(clr.orderId())) {
            throw new ConflictException("Order with id " + clr.orderId() + " already exists");
        }

        // we are not doing bipartite graph matching algorithms here :)
        // instead, we just find each package a locker. dead simple.

        // for INCOMING packages, there is no sense to make a deadline now
        ZonedDateTime deadline = null;
        if (type == OrderType.OUTGOING) {
            deadline = decideDeadline(type);
        }

        String secretCode = generateSecretCode();

        Locker[] lockers = lockerService.reserveLockers(clr, apache.lockers());

        logger.info("Creating an order with ID: {}, type: {}, deadline: {}, secretCode: {}", clr.orderId(), type,
                deadline, secretCode);
        orderService.addOrder(clr.orderId(), type, deadline, secretCode);

        logger.info("Adding packages {} to the database for order {}", clr.packageId(), clr.orderId());
        List<Package> packagesToAdd = IntStream.range(0, clr.count())
            .mapToObj(i -> new Package(clr.packageId()[i], clr.orderId()))
            .toList();
        packageService.addPackages(packagesToAdd);

        logger.info("Assigning packages {} to lockers {} for order {} in apache {}", clr.packageId(),
                IntStream.range(0, clr.count())
                        .mapToObj(i -> lockers[i].index()).toArray(),
                clr.orderId(), apacheId);
        int[] lockerIndices = IntStream.range(0, clr.count())
            .map(i -> lockers[i].index())
            .toArray();
        lockerService.updatePackageIds(apacheId, lockerIndices, clr.packageId());

        return new LockersReservation(deadline, clr.count(), clr.packageId(),
                IntStream.range(0, clr.count()).map(i -> lockers[i].index()).toArray());
    }

    /**
     * Reserves lockers for an incoming order and runs the courier delivery pipeline
     * internally (open lockers + declare delivered), so the order reaches
     * WAITING_IN_APACHE without a separate courier API call.
     */
    @Transactional
    public IncomingReservationResult reserveIncomingWithCourierPipeline(String apacheId,
            CreateLockersReservation clr, List<PackageRequest> packages) {
        LockersReservation reservation = reserveLockers(apacheId, clr, OrderType.INCOMING);

        DeliveryRequest deliveryRequest = new DeliveryRequest(clr.orderId(), packages);
        List<LockerAssignmentResponse> lockerAssignments = courierService.requestLockers(apacheId, deliveryRequest);
        OrderDeadlinesResponse deadlines = courierService.declareOrderDelivered(apacheId,
                new OrderRequest(clr.orderId()));

        return new IncomingReservationResult(reservation, deadlines, lockerAssignments);
    }

    /** Outgoing reservation is a no-op; only verifies the apache exists. */
    public void acknowledgeOutgoingReservation(String apacheId) {
        apacheService.findById(apacheId);
    }

    /** Outgoing cancellation is a no-op; only verifies the apache exists. */
    public void acknowledgeOutgoingCancellation(String apacheId) {
        apacheService.findById(apacheId);
    }

    /** Outgoing deposit is a no-op; only verifies the apache exists. */
    public List<Locker> acknowledgeOutgoingDeposit(String apacheId) {
        apacheService.findById(apacheId);
        return Collections.emptyList();
    }

    /**
     * Returns the secret code for an existing order after verifying that the apache
     * exists.
     *
     * @param apacheId ID of the apache.
     * @param orderId  ID of the order.
     * @return Secret code associated with the order.
     * @throws NotFoundException If the order does not exist.
     */
    public String getSecretCode(String apacheId, String orderId) {
        logger.info("Getting secret code for order {} in apache {}", orderId, apacheId);

        Apache apache = apacheService.findById(apacheId); // to make sure the apache exists
        if (!orderService.orderExists(orderId)) {
            throw new NotFoundException("Order with id " + orderId + " does not exist");
        }

        return orderService.getOrder(orderId).secretCode();
    }

    /**
     * Returns the deadline for an existing order after verifying that the apache
     * exists.
     *
     * @param apacheId ID of the apache.
     * @param orderId  ID of the order.
     * @return Deadline associated with the order.
     * @throws NotFoundException If the order does not exist.
     */
    public ZonedDateTime getDeadline(String apacheId, String orderId) {
        logger.info("Getting deadline for order {} in apache {}", orderId, apacheId);

        Apache apache = apacheService.findById(apacheId); // to make sure the apache exists
        if (!orderService.orderExists(orderId)) {
            throw new NotFoundException("Order with id " + orderId + " does not exist");
        }

        return orderService.getOrder(orderId).deadline();
    }

    /**
     * Opens lockers for an incoming order after verifying the apache, order
     * existence,
     * and secret code. At the same time clears package_id from the lockers in the
     * database, so they become available for future reservations.
     *
     * @param apacheId   ID of the apache.
     * @param orderId    ID of the order.
     * @param secretCode Secret code to verify the order.
     * @return List of opened lockers associated with the order.
     * @throws NotFoundException If the apache or order does not exist.
     * @throws ConflictException If the provided secret code is incorrect.
     * @throws ConfictException  If there is an issue with opening the lockers
     *                           (e.g., lockers are already open or package_id
     *                           cannot be cleared).
     */
    @Transactional
    public List<Locker> receiveIncomingOrder(String apacheId, String orderId, String secretCode) {
        logger.info("Receiving incoming order {} in apache {}", orderId, apacheId);

        Apache apache = apacheService.findById(apacheId); // to make sure the apache exists
        if (!orderService.orderExists(orderId)) {
            throw new NotFoundException("Order with id " + orderId + " does not exist");
        }

        Order order = orderService.getOrder(orderId);
        if (order.type() != OrderType.INCOMING) {
            throw new ConflictException("Order with id " + orderId + " is not an incoming order");
        }
        if (order.status() != OrderStatus.WAITING_IN_APACHE) {
            throw new ConflictException("Order with id " + orderId + " is not waiting in apache");
        }

        if (!order.secretCode().equals(secretCode)) {
            throw new ConflictException("Provided secret code is incorrect");
        }

        List<Locker> lockers = lockerService.getLockersForOrder(apacheId, orderId);
        lockerService.openLockers(lockers);
        orderService.unassignPackagesFromLockers(lockers);
        orderService.setOrderStatus(orderId, OrderStatus.PICKED_UP_BY_USER);
        return lockers;
    }

    /**
     * Opens lockers for an outgoing order after verifying the apache, order
     * existence, and secret code. At the same time clears package_id from the
     * lockers in the database, so they become available for future reservations.
     *
     * @param apacheId   ID of the apache.
     * @param orderId    ID of the order.
     * @param secretCode Secret code to verify the order.
     * @return List of opened lockers associated with the order.
     * @throws NotFoundException If the apache or order does not exist.
     * @throws ConflictException If the provided secret code is incorrect or the
     *                           order is not an outgoing order or is not going to
     *                           apache.
     * @throws ConfictException  If there is an issue with opening the lockers
     */
    @Transactional
    public List<Locker> receiveOutgoingOrder(String apacheId, String orderId, String secretCode) {
        logger.info("Receiving outgoing order {} in apache {}", orderId, apacheId);

        Apache apache = apacheService.findById(apacheId); // to make sure the apache exists
        if (!orderService.orderExists(orderId)) {
            throw new NotFoundException("Order with id " + orderId + " does not exist");
        }

        Order order = orderService.getOrder(orderId);
        if (order.type() != OrderType.OUTGOING) {
            throw new ConflictException("Order with id " + orderId + " is not an outgoing order");
        }
        if (order.status() != OrderStatus.GOING_TO_APACHE) {
            throw new ConflictException("Order with id " + orderId + " is not going to apache");
        }

        if (!order.secretCode().equals(secretCode)) {
            throw new ConflictException("Provided secret code is incorrect");
        }

        List<Locker> lockers = lockerService.getLockersForOrder(apacheId, orderId);
        lockerService.openLockers(lockers);
        orderService.unassignPackagesFromLockers(lockers);
        orderService.setOrderStatus(orderId, OrderStatus.WAITING_IN_APACHE);
        return lockers;
    }

    @Transactional
    public void cancelIncomingOrder(String apacheId, String orderId) {
        logger.info("Cancelling incoming order {} in apache {}", orderId, apacheId);

        Apache apache = apacheService.findById(apacheId); // to make sure the apache exists
        if (!orderService.orderExists(orderId)) {
            throw new NotFoundException("Order with id " + orderId + " does not exist");
        }

        Order order = orderService.getOrder(orderId);
        if (order.type() != OrderType.INCOMING) {
            throw new ConflictException("Order with id " + orderId + " is not an incoming order");
        }
        if (order.status() != OrderStatus.GOING_TO_APACHE) {
            throw new ConflictException("Order with id " + orderId + " is not going to apache");
        }

        List<Locker> lockers = lockerService.getLockersForOrder(apacheId, orderId);
        orderService.unassignPackagesFromLockers(lockers);
        packageService.deletePackagesForOrder(orderId);
        orderService.deleteOrder(orderId);
    }

    @Transactional
    public void cancelOutgoingOrder(String apacheId, String orderId) {
        logger.info("Cancelling outgoing order {} in apache {}", orderId, apacheId);

        Apache apache = apacheService.findById(apacheId); // to make sure the apache exists
        if (!orderService.orderExists(orderId)) {
            throw new NotFoundException("Order with id " + orderId + " does not exist");
        }

        Order order = orderService.getOrder(orderId);
        if (order.type() != OrderType.OUTGOING) {
            throw new ConflictException("Order with id " + orderId + " is not an outgoing order");
        }
        if (order.status() != OrderStatus.GOING_TO_APACHE) {
            throw new ConflictException("Order with id " + orderId + " is not going to apache");
        }

        List<Locker> lockers = lockerService.getLockersForOrder(apacheId, orderId);
        orderService.unassignPackagesFromLockers(lockers);
        packageService.deletePackagesForOrder(orderId);
        orderService.deleteOrder(orderId);
    }
}