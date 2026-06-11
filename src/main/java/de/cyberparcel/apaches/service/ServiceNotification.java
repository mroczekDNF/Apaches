package de.cyberparcel.apaches.service;

import java.time.format.DateTimeFormatter;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import de.cyberparcel.apaches.client.events.ParcelReadyPayload;
import de.cyberparcel.apaches.client.events.ParcelReturnedPayload;
import de.cyberparcel.apaches.client.orders.Team2OrderResponse;
import de.cyberparcel.apaches.client.orders.Team2PackageResponse;
import de.cyberparcel.apaches.entity.Apache;
import de.cyberparcel.apaches.entity.Order;
import de.cyberparcel.apaches.exceptions.ConflictException;

@Service
public class ServiceNotification {

    private static final Logger logger = LoggerFactory.getLogger(ServiceNotification.class);
    private static final DateTimeFormatter ISO_INSTANT = DateTimeFormatter.ISO_INSTANT;
    private static final long TEAM2_SYNC_DELAY_MS = 500;

    private final Team2OrderService team2OrderService;
    private final Team6EventService team6EventService;
    private final OrderService orderService;
    private final ApacheService apacheService;

    public ServiceNotification(
            Team2OrderService team2OrderService,
            Team6EventService team6EventService,
            OrderService orderService,
            ApacheService apacheService) {
        this.team2OrderService = team2OrderService;
        this.team6EventService = team6EventService;
        this.orderService = orderService;
        this.apacheService = apacheService;
    }

    public void notifyParcelReady(String apacheId, String orderId) {
        Team2OrderResponse team2Order = fetchTeam2Order(orderId);
        validateDestApach(apacheId, team2Order);

        Order localOrder = orderService.getOrder(orderId);
        Apache apache = apacheService.findById(apacheId);

        if (localOrder.deadline() == null) {
            throw new ConflictException("Order " + orderId + " has no pickup deadline set");
        }

        ParcelReadyPayload payload = new ParcelReadyPayload(
                localOrder.secretCode(),
                apache.location(),
                ISO_INSTANT.format(localOrder.deadline().toInstant()));

        team6EventService.sendParcelReady(team2Order.receiverId(), team2Order.id(), payload);
        logger.info("Sent PARCEL_READY for order {} to user {}", team2Order.id(), team2Order.receiverId());
    }

    /**
     * Notifies the receiver that a parcel was not collected and is being returned.
     * Ready to call from return / expiry flows once implemented.
     */
    public void notifyParcelReturned(String apacheId, String orderId, String reason) {
        Team2OrderResponse team2Order = fetchTeam2Order(orderId);
        validateDestApach(apacheId, team2Order);

        Order localOrder = orderService.getOrder(orderId);
        String parcelId = resolveParcelId(team2Order.packages(), orderId);
        String returnDeadline = localOrder.deadline() != null
                ? ISO_INSTANT.format(localOrder.deadline().toInstant())
                : null;

        ParcelReturnedPayload payload = new ParcelReturnedPayload(parcelId, reason, returnDeadline);

        team6EventService.sendParcelReturned(team2Order.receiverId(), team2Order.id(), payload);
        logger.info("Sent PARCEL_RETURNED for order {} to user {}", team2Order.id(), team2Order.receiverId());
    }

    private Team2OrderResponse fetchTeam2Order(String orderId) {
        try {
            Thread.sleep(TEAM2_SYNC_DELAY_MS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for team2 order sync", ex);
        }
        return team2OrderService.getOrder(orderId);
    }

    private void validateDestApach(String apacheId, Team2OrderResponse team2Order) {
        if (team2Order.destApachId() != null && !team2Order.destApachId().equals(apacheId)) {
            throw new ConflictException(
                    "Order " + team2Order.id() + " is destined for apach " + team2Order.destApachId()
                            + ", not " + apacheId);
        }
    }

    private String resolveParcelId(List<Team2PackageResponse> packages, String orderId) {
        if (packages != null && !packages.isEmpty() && packages.get(0).id() != null) {
            return packages.get(0).id();
        }
        return orderId;
    }
}
