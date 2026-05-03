package de.cyberparcel.apaches.service;

import java.time.Clock;
import java.time.ZonedDateTime;
import java.util.stream.IntStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import de.cyberparcel.apaches.entity.Apache;
import de.cyberparcel.apaches.entity.Locker;
import de.cyberparcel.apaches.exceptions.ConflictException;
import de.cyberparcel.apaches.exceptions.NotFoundException;
import de.cyberparcel.apaches.model.CreateLockersReservation;
import de.cyberparcel.apaches.model.LockersReservation;
import de.cyberparcel.apaches.model.OrderType;

@Service
public class UserService {
    private static final int INCOMING_DEADLINE_SHIFT_DAYS = 7;
    private static final int OUTGOING_DEADLINE_SHIFT_DAYS = 7;

    private static final Logger logger = LoggerFactory.getLogger(UserService.class);
    private final ApacheService apacheService;
    private final OrderService orderService;
    private final LockerService lockerService;
    private final ClockService clock;

    public UserService(ApacheService apacheService, OrderService orderService, LockerService lockerService, ClockService clock) {
        this.apacheService = apacheService;
        this.orderService = orderService;
        this.lockerService = lockerService;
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
            return ZonedDateTime.now(clock.getClock()).plusDays(INCOMING_DEADLINE_SHIFT_DAYS);
        } else if (type == OrderType.OUTGOING) {
            return ZonedDateTime.now(clock.getClock()).plusDays(OUTGOING_DEADLINE_SHIFT_DAYS);
        }

        return null;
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

        Locker[] lockers = lockerService.reserveLockers(clr, apache.lockers());

        logger.info("Reserving lockers {} for order {} ({}) in apache {}", IntStream.range(0, clr.count())
                .mapToObj(i -> lockers[i].index()).toArray(), clr.orderId(), type, apacheId);

        orderService.addOrder(clr.orderId(), type, lockers, deadline);
        return new LockersReservation(deadline, clr.count(), clr.packageId(),
                IntStream.range(0, clr.count()).map(i -> lockers[i].index()).toArray());
    }
}
