package de.cyberparcel.apaches.controller;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import de.cyberparcel.apaches.entity.Locker;
import de.cyberparcel.apaches.dto.LockerAssignmentResponse;
import de.cyberparcel.apaches.dto.OpenLockersResponse;
import de.cyberparcel.apaches.dto.OrderDeadlinesResponse;
import de.cyberparcel.apaches.dto.OrderRequest;
import de.cyberparcel.apaches.dto.PackageRequest;
import de.cyberparcel.apaches.dto.PickupOrSendRequest;
import de.cyberparcel.apaches.dto.ReservationRequest;
import de.cyberparcel.apaches.dto.ReservationResponse;
import de.cyberparcel.apaches.dto.SecretCodeDto;
import de.cyberparcel.apaches.dto.UserReceiveCodeResponse;
import de.cyberparcel.apaches.exceptions.BadRequestException;
import de.cyberparcel.apaches.model.CreateLockersReservation;
import de.cyberparcel.apaches.model.LockersReservation;
import de.cyberparcel.apaches.model.OrderType;
import de.cyberparcel.apaches.service.ApacheService;
import de.cyberparcel.apaches.service.UserService;

@RestController
public class UserController {
    Logger logger = LoggerFactory.getLogger(AdminController.class);

    private final UserService userService;
    private final ApacheService apacheService;

    public UserController(UserService userService, ApacheService apacheService) {
        this.userService = userService;
        this.apacheService = apacheService;
    }

    @PostMapping("/v1/u/apaches/{id}/incoming-reservations")
    public ResponseEntity<?> makeIncomingReservation(@PathVariable String id, @RequestBody ReservationRequest request) {
        logger.info("Received incoming reservation request for Apache with ID = {}: {}", id, request);

        if (request.orderId() == null) {
            throw new BadRequestException("order_id is required");
        }

        if (request.packages() == null) {
            throw new BadRequestException("packages is required");
        }

        for (PackageRequest p : request.packages()) {
            if (p.packageId() == null) {
                throw new BadRequestException("a package is missing package_id");
            }

            if (p.dimensions() == null) {
                throw new BadRequestException("a package is missing dimensions");
            }
        }

        CreateLockersReservation clr = new CreateLockersReservation(
                request.packages().size(),
                request.orderId(),
                request.packages().stream()
                        .map(PackageRequest::packageId)
                        .toArray(String[]::new),
                request.packages().stream()
                        .mapToInt(p -> p.dimensions().widthMm())
                        .toArray(),
                request.packages().stream()
                        .mapToInt(p -> p.dimensions().heightMm())
                        .toArray(),
                request.packages().stream()
                        .mapToInt(p -> p.dimensions().depthMm())
                        .toArray());

        LockersReservation reservation = userService.reserveLockers(id, clr, OrderType.INCOMING);
        logger.info("Created a reservation with deadline: {}", reservation.deadline());

        ReservationResponse res = new ReservationResponse(
                new OrderDeadlinesResponse(reservation.deadline()),
                IntStream.range(0, reservation.count())
                        .mapToObj(i -> new LockerAssignmentResponse(reservation.packageId()[i],
                                reservation.lockerIndex()[i]))
                        .collect(Collectors.toList()));

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(res);
    }

    @DeleteMapping("/v1/u/apaches/{id}/incoming-reservations")
    public ResponseEntity<?> cancelIncomingReservation(@PathVariable String id, @RequestBody OrderRequest request) {
        logger.info("Received incoming reservation cancellation request for Apache with ID = {}: {}", id, request);

        if (request.orderId() == null) {
            throw new BadRequestException("order_id is required");
        }

        userService.cancelIncomingOrder(id, request.orderId());
        return ResponseEntity
                .status(HttpStatus.NO_CONTENT)
                .build();
    }

    @PostMapping("/v1/u/apaches/{id}/outgoing-reservations")
    public ResponseEntity<?> makeOutgoingReservation(@PathVariable String id, @RequestBody ReservationRequest request) {
        logger.info("Received outgoing reservation request for Apache with ID = {}: {}", id, request);

        if (request.orderId() == null) {
            throw new BadRequestException("order_id is required");
        }

        if (request.packages() == null) {
            throw new BadRequestException("packages is required");
        }

        for (PackageRequest p : request.packages()) {
            if (p.packageId() == null) {
                throw new BadRequestException("a package is missing package_id");
            }

            if (p.dimensions() == null) {
                throw new BadRequestException("a package is missing dimensions");
            }
        }

        CreateLockersReservation clr = new CreateLockersReservation(
                request.packages().size(),
                request.orderId(),
                request.packages().stream()
                        .map(PackageRequest::packageId)
                        .toArray(String[]::new),
                request.packages().stream()
                        .mapToInt(p -> p.dimensions().widthMm())
                        .toArray(),
                request.packages().stream()
                        .mapToInt(p -> p.dimensions().heightMm())
                        .toArray(),
                request.packages().stream()
                        .mapToInt(p -> p.dimensions().depthMm())
                        .toArray());

        LockersReservation reservation = userService.reserveLockers(id, clr, OrderType.OUTGOING);
        logger.info("Created a reservation with deadline: {}", reservation.deadline());

        ReservationResponse res = new ReservationResponse(
                new OrderDeadlinesResponse(reservation.deadline()),
                IntStream.range(0, reservation.count())
                        .mapToObj(i -> new LockerAssignmentResponse(reservation.packageId()[i],
                                reservation.lockerIndex()[i]))
                        .collect(Collectors.toList()));

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(res);
    }

    @DeleteMapping("/v1/u/apaches/{id}/outgoing-reservations")
    public ResponseEntity<?> cancelOutgoingReservation(@PathVariable String id, @RequestBody OrderRequest request) {
        logger.info("Received outgoing reservation cancellation request for Apache with ID = {}: {}", id, request);

        if (request.orderId() == null) {
            throw new BadRequestException("order_id is required");
        }

        userService.cancelOutgoingOrder(id, request.orderId());
        return ResponseEntity
                .status(HttpStatus.NO_CONTENT)
                .build();
    }

    @PostMapping("/v1/u/apaches/{id}/codes")
    public ResponseEntity<?> receiveCode(@PathVariable String id, @RequestBody OrderRequest request) {
        logger.info("Received code request for Apache with ID = {}: {}", id, request);

        if (request.orderId() == null) {
            throw new BadRequestException("order_id is required");
        }

        String code = userService.getSecretCode(id, request.orderId());
        ZonedDateTime deadline = userService.getDeadline(id, request.orderId());
        logger.info("Returning code: {}", code);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new UserReceiveCodeResponse(new SecretCodeDto(code), new OrderDeadlinesResponse(deadline)));
    }

    @PostMapping("/v1/u/apaches/{id}/incoming")
    public ResponseEntity<?> receiveIncomingOrder(@PathVariable String id, @RequestBody PickupOrSendRequest request) {
        logger.info("Received incoming order for Apache with ID = {}: {}", id, request);

        if (request.orderId() == null) {
            throw new BadRequestException("order_id is required");
        }
        if (request.secretCode() == null) {
            throw new BadRequestException("secret_code is required");
        }

        List<Locker> lockers = userService.receiveIncomingOrder(id, request.orderId(), request.secretCode().code());
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new OpenLockersResponse(lockers.stream().map(Locker::index).collect(Collectors.toList())));
    }

    @PostMapping("/v1/u/apaches/{id}/outgoing")
    public ResponseEntity<?> receiveOutgoingOrder(@PathVariable String id, @RequestBody PickupOrSendRequest request) {
        logger.info("Received outgoing order for Apache with ID = {}: {}", id, request);

        if (request.orderId() == null) {
            throw new BadRequestException("order_id is required");
        }
        if (request.secretCode() == null) {
            throw new BadRequestException("secret_code is required");
        }

        List<Locker> lockers = userService.receiveOutgoingOrder(id, request.orderId(), request.secretCode().code());
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new OpenLockersResponse(lockers.stream().map(Locker::index).collect(Collectors.toList())));
    }

    @PostMapping("/v1/u/apaches/{id}/reports")
    public String reportIssue(@PathVariable String id) {
        return "Not yet";
    }
}
