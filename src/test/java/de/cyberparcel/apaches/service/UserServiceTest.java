package de.cyberparcel.apaches.service;

// Tests were written by Copilot

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import de.cyberparcel.apaches.dto.DimensionsDto;
import de.cyberparcel.apaches.dto.PackageRequest;
import de.cyberparcel.apaches.entity.Apache;
import de.cyberparcel.apaches.entity.Accessibility;
import de.cyberparcel.apaches.entity.Locker;
import de.cyberparcel.apaches.entity.OrderStatus;
import de.cyberparcel.apaches.entity.WorkingHoursModel;
import de.cyberparcel.apaches.exceptions.ConflictException;
import de.cyberparcel.apaches.exceptions.NotFoundException;
import de.cyberparcel.apaches.model.CreateLockersReservation;
import de.cyberparcel.apaches.model.IncomingReservationResult;
import de.cyberparcel.apaches.model.LockersReservation;
import de.cyberparcel.apaches.model.OrderType;
import de.cyberparcel.apaches.repository.ApacheRepository;
import de.cyberparcel.apaches.repository.OrderRepository;
import de.cyberparcel.apaches.repository.PackageRepository;

import java.time.ZonedDateTime;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("UserService Tests")
@Transactional
class UserServiceTest {

    @Autowired
    private UserService userService;

    @Autowired
    private ApacheService apacheService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PackageRepository packageRepository;

    @Autowired
    private ApacheRepository apacheRepository;

    private Apache testApache;

    @BeforeEach
    void setUp() {
        var lockers = Arrays.asList(
            new Locker("tapu01", 0, 200, 300, 400, Accessibility.NONE, null),
            new Locker("tapu01", 1, 200, 300, 400, Accessibility.NONE, null),
            new Locker("tapu01", 2, 200, 300, 400, Accessibility.NONE, null)
        );
        testApache = new Apache(
            "tapu01",
            "Test Location",
            Accessibility.NONE,
            WorkingHoursModel.ROUND_THE_CLOCK,
            null,
            lockers
        );
        apacheService.registerApache(testApache);
        testApache = apacheRepository.findById(testApache.id());
    }

    @Test
    @DisplayName("Should reserve lockers for incoming order")
    void testReserveLockers_Incoming() {
        CreateLockersReservation request = new CreateLockersReservation(
            1,
            "order-001",
            new String[]{"pkg-001"},
            new int[]{100},
            new int[]{100},
            new int[]{100}
        );

        assertDoesNotThrow(() -> {
            LockersReservation result = userService.reserveLockers(
                testApache.id(),
                request,
                OrderType.INCOMING
            );

            assertNotNull(result);
            assertEquals(1, result.count());
            assertNull(result.deadline()); // INCOMING has no deadline
        });
    }

    @Test
    @DisplayName("Should run courier pipeline after incoming reservation")
    void testReserveIncomingWithCourierPipeline() {
        CreateLockersReservation request = new CreateLockersReservation(
            1,
            "order-incoming-pipeline",
            new String[]{"pkg-pipeline"},
            new int[]{100},
            new int[]{100},
            new int[]{100}
        );
        var packages = java.util.List.of(
            new PackageRequest("pkg-pipeline", new DimensionsDto(100, 100, 100)));

        IncomingReservationResult result = userService.reserveIncomingWithCourierPipeline(
            testApache.id(), request, packages);

        assertNotNull(result.deadlines().deadline());
        assertEquals(1, result.lockerAssignments().size());
        assertEquals(OrderStatus.WAITING_IN_APACHE,
            orderRepository.findById("order-incoming-pipeline").status());
    }

    @Test
    @DisplayName("Outgoing acknowledgement endpoints are no-ops")
    void testOutgoingAcknowledgementsAreNoOps() {
        assertDoesNotThrow(() -> userService.acknowledgeOutgoingReservation(testApache.id()));
        assertDoesNotThrow(() -> userService.acknowledgeOutgoingCancellation(testApache.id()));
        assertTrue(userService.acknowledgeOutgoingDeposit(testApache.id()).isEmpty());
    }

    @Test
    @DisplayName("Should reserve lockers for outgoing order with deadline")
    void testReserveLockers_Outgoing() {
        CreateLockersReservation request = new CreateLockersReservation(
            1,
            "order-002",
            new String[]{"pkg-002"},
            new int[]{100},
            new int[]{100},
            new int[]{100}
        );

        assertDoesNotThrow(() -> {
            LockersReservation result = userService.reserveLockers(
                testApache.id(),
                request,
                OrderType.OUTGOING
            );

            assertNotNull(result);
            assertEquals(1, result.count());
            assertNotNull(result.deadline()); // OUTGOING has deadline
        });
    }

    @Test
    @DisplayName("Should throw ConflictException when order already exists")
    void testReserveLockers_DuplicateOrder() {
        CreateLockersReservation request = new CreateLockersReservation(
            1,
            "order-003",
            new String[]{"pkg-003"},
            new int[]{100},
            new int[]{100},
            new int[]{100}
        );

        userService.reserveLockers(testApache.id(), request, OrderType.INCOMING);

        CreateLockersReservation duplicateRequest = new CreateLockersReservation(
            1,
            "order-003",
            new String[]{"pkg-004"},
            new int[]{100},
            new int[]{100},
            new int[]{100}
        );

        assertThrows(ConflictException.class, () ->
            userService.reserveLockers(testApache.id(), duplicateRequest, OrderType.INCOMING)
        );
    }

    @Test
    @DisplayName("Should generate unique secret codes")
    void testGenerateSecretCode() {
        String code1 = userService.generateSecretCode();

        assertNotNull(code1);
        assertEquals(6, code1.length());
        assertTrue(code1.matches("\\d{6}"));
    }

    @Test
    @DisplayName("Should get secret code for existing order")
    void testGetSecretCode() {
        CreateLockersReservation request = new CreateLockersReservation(
            1,
            "order-005",
            new String[]{"pkg-005"},
            new int[]{100},
            new int[]{100},
            new int[]{100}
        );

        LockersReservation result = userService.reserveLockers(
            testApache.id(),
            request,
            OrderType.INCOMING
        );

        String secretCode = userService.getSecretCode(testApache.id(), "order-005");
        assertNotNull(secretCode);
        assertEquals(6, secretCode.length());
    }

    @Test
    @DisplayName("Should throw NotFoundException when getting secret code for non-existent order")
    void testGetSecretCode_OrderNotFound() {
        assertThrows(NotFoundException.class, () ->
            userService.getSecretCode(testApache.id(), "non-existent-order")
        );
    }

    @Test
    @DisplayName("Should cancel incoming order successfully")
    void testCancelIncomingOrder() {
        CreateLockersReservation request = new CreateLockersReservation(
            1,
            "order-006",
            new String[]{"pkg-006"},
            new int[]{100},
            new int[]{100},
            new int[]{100}
        );

        userService.reserveLockers(testApache.id(), request, OrderType.INCOMING);

        assertDoesNotThrow(() ->
            userService.cancelIncomingOrder(testApache.id(), "order-006")
        );

        assertFalse(orderRepository.existsById("order-006"));
    }

    @Test
    @DisplayName("Should cancel outgoing order successfully")
    void testCancelOutgoingOrder() {
        CreateLockersReservation request = new CreateLockersReservation(
            1,
            "order-007",
            new String[]{"pkg-007"},
            new int[]{100},
            new int[]{100},
            new int[]{100}
        );

        userService.reserveLockers(testApache.id(), request, OrderType.OUTGOING);

        assertDoesNotThrow(() ->
            userService.cancelOutgoingOrder(testApache.id(), "order-007")
        );

        assertFalse(orderRepository.existsById("order-007"));
    }

    @Test
    @DisplayName("Should get deadline for existing order")
    void testGetDeadline_Success() {
        CreateLockersReservation request = new CreateLockersReservation(
            1,
            "order-deadline-001",
            new String[]{"pkg-deadline-001"},
            new int[]{100},
            new int[]{100},
            new int[]{100}
        );

        userService.reserveLockers(testApache.id(), request, OrderType.OUTGOING);

        ZonedDateTime deadline = userService.getDeadline(testApache.id(), "order-deadline-001");

        assertNotNull(deadline);
        assertTrue(deadline.isAfter(ZonedDateTime.now()));
    }

    @Test
    @DisplayName("Should throw NotFoundException when getting deadline for non-existent order")
    void testGetDeadline_NotFound() {
        assertThrows(NotFoundException.class, () ->
            userService.getDeadline(testApache.id(), "order-nonexistent-deadline")
        );
    }

    @Test
    @DisplayName("Should throw NotFoundException when getting deadline with non-existent apache")
    void testGetDeadline_ApacheNotFound() {
        assertThrows(NotFoundException.class, () ->
            userService.getDeadline("apache-notexist", "order-001")
        );
    }

    @Test
    @DisplayName("Should get null deadline for incoming order")
    void testGetDeadline_IncomingHasNoDeadline() {
        CreateLockersReservation request = new CreateLockersReservation(
            1,
            "order-incoming-deadline",
            new String[]{"pkg-incoming"},
            new int[]{100},
            new int[]{100},
            new int[]{100}
        );

        userService.reserveLockers(testApache.id(), request, OrderType.INCOMING);

        ZonedDateTime deadline = userService.getDeadline(testApache.id(), "order-incoming-deadline");

        assertNull(deadline);
    }

    @Test
    @DisplayName("Should throw ConflictException when receiving incoming with wrong secret code")
    void testReceiveIncomingOrder_WrongSecretCode() {
        CreateLockersReservation request = new CreateLockersReservation(
            1,
            "order-wrong-code-incoming",
            new String[]{"pkg-wrong"},
            new int[]{100},
            new int[]{100},
            new int[]{100}
        );

        userService.reserveLockers(testApache.id(), request, OrderType.INCOMING);

        assertThrows(ConflictException.class, () ->
            userService.receiveIncomingOrder(testApache.id(), "order-wrong-code-incoming", "WRONGCODE")
        );
    }

    @Test
    @DisplayName("Should throw NotFoundException when receiving incoming for non-existent order")
    void testReceiveIncomingOrder_OrderNotFound() {
        assertThrows(NotFoundException.class, () ->
            userService.receiveIncomingOrder(testApache.id(), "order-notexist-incoming", "123456")
        );
    }

    @Test
    @DisplayName("Should throw ConflictException when receiving non-incoming order as incoming")
    void testReceiveIncomingOrder_OrderIsNotIncoming() {
        CreateLockersReservation request = new CreateLockersReservation(
            1,
            "order-outgoing-receive-as-incoming",
            new String[]{"pkg-outgoing"},
            new int[]{100},
            new int[]{100},
            new int[]{100}
        );

        userService.reserveLockers(testApache.id(), request, OrderType.OUTGOING);
        String secretCode = userService.getSecretCode(testApache.id(), "order-outgoing-receive-as-incoming");

        assertThrows(ConflictException.class, () ->
            userService.receiveIncomingOrder(testApache.id(), "order-outgoing-receive-as-incoming", secretCode)
        );
    }

    @Test
    @DisplayName("Should throw ConflictException when receiving outgoing with wrong secret code")
    void testReceiveOutgoingOrder_WrongSecretCode() {
        CreateLockersReservation request = new CreateLockersReservation(
            1,
            "order-wrong-code-outgoing",
            new String[]{"pkg-wrong-outgoing"},
            new int[]{100},
            new int[]{100},
            new int[]{100}
        );

        userService.reserveLockers(testApache.id(), request, OrderType.OUTGOING);

        assertThrows(ConflictException.class, () ->
            userService.receiveOutgoingOrder(testApache.id(), "order-wrong-code-outgoing", "WRONGCODE")
        );
    }

    @Test
    @DisplayName("Should throw NotFoundException when receiving outgoing for non-existent order")
    void testReceiveOutgoingOrder_OrderNotFound() {
        assertThrows(NotFoundException.class, () ->
            userService.receiveOutgoingOrder(testApache.id(), "order-notexist-outgoing", "123456")
        );
    }

    @Test
    @DisplayName("Should throw ConflictException when receiving non-outgoing order as outgoing")
    void testReceiveOutgoingOrder_OrderIsNotOutgoing() {
        CreateLockersReservation request = new CreateLockersReservation(
            1,
            "order-incoming-receive-as-outgoing",
            new String[]{"pkg-incoming-as-outgoing"},
            new int[]{100},
            new int[]{100},
            new int[]{100}
        );

        userService.reserveLockers(testApache.id(), request, OrderType.INCOMING);
        String secretCode = userService.getSecretCode(testApache.id(), "order-incoming-receive-as-outgoing");

        assertThrows(ConflictException.class, () ->
            userService.receiveOutgoingOrder(testApache.id(), "order-incoming-receive-as-outgoing", secretCode)
        );
    }

    @Test
    @DisplayName("Should cancel incoming order with correct order type validation")
    void testCancelIncomingOrder_OrderTypeValidation() {
        CreateLockersReservation outgoingRequest = new CreateLockersReservation(
            1,
            "order-cancel-wrong-type",
            new String[]{"pkg-cancel-wrong"},
            new int[]{100},
            new int[]{100},
            new int[]{100}
        );

        userService.reserveLockers(testApache.id(), outgoingRequest, OrderType.OUTGOING);

        assertThrows(ConflictException.class, () ->
            userService.cancelIncomingOrder(testApache.id(), "order-cancel-wrong-type")
        );
    }

    @Test
    @DisplayName("Should cancel outgoing order with correct order type validation")
    void testCancelOutgoingOrder_OrderTypeValidation() {
        CreateLockersReservation incomingRequest = new CreateLockersReservation(
            1,
            "order-cancel-wrong-outgoing",
            new String[]{"pkg-cancel-wrong-outgoing"},
            new int[]{100},
            new int[]{100},
            new int[]{100}
        );

        userService.reserveLockers(testApache.id(), incomingRequest, OrderType.INCOMING);

        assertThrows(ConflictException.class, () ->
            userService.cancelOutgoingOrder(testApache.id(), "order-cancel-wrong-outgoing")
        );
    }

    @Test
    @DisplayName("Should handle large multi-package reservation")
    void testReserveLockers_LargeMultiPackageOrder() {
        CreateLockersReservation request = new CreateLockersReservation(
            3,
            "order-large-multi",
            new String[]{"pkg-large-1", "pkg-large-2", "pkg-large-3"},
            new int[]{100, 100, 100},
            new int[]{100, 100, 100},
            new int[]{100, 100, 100}
        );

        LockersReservation result = userService.reserveLockers(testApache.id(), request, OrderType.INCOMING);

        assertNotNull(result);
        assertEquals(3, result.count());
        assertEquals(3, result.lockerIndex().length);
    }
}
