package de.cyberparcel.apaches.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import de.cyberparcel.apaches.dto.DeliveryRequest;
import de.cyberparcel.apaches.dto.DimensionsDto;
import de.cyberparcel.apaches.dto.LockerAssignmentResponse;
import de.cyberparcel.apaches.dto.OrderDeadlinesResponse;
import de.cyberparcel.apaches.dto.OrderRequest;
import de.cyberparcel.apaches.dto.PackageRequest;
import de.cyberparcel.apaches.entity.Apache;
import de.cyberparcel.apaches.entity.Accessibility;
import de.cyberparcel.apaches.entity.Locker;
import de.cyberparcel.apaches.entity.Order;
import de.cyberparcel.apaches.entity.OrderStatus;
import de.cyberparcel.apaches.entity.WorkingHoursModel;
import de.cyberparcel.apaches.exceptions.ConflictException;
import de.cyberparcel.apaches.exceptions.NotFoundException;
import de.cyberparcel.apaches.model.CreateLockersReservation;
import de.cyberparcel.apaches.model.OrderType;
import de.cyberparcel.apaches.repository.ApacheRepository;
import de.cyberparcel.apaches.repository.OrderRepository;
import de.cyberparcel.apaches.repository.PackageRepository;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("CourierService Tests")
@Transactional
class CourierServiceTest {

    @Autowired
    private CourierService courierService;

    @Autowired
    private UserService userService;

    @MockBean
    private ServiceNotification serviceNotification;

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
        testApache = new Apache(
            "tapco1",
            "Test Location",
            Accessibility.NONE,
            WorkingHoursModel.ROUND_THE_CLOCK,
            null,
            Arrays.asList(
                new Locker("tapco1", 0, 300, 400, 500, Accessibility.NONE, null),
                new Locker("tapco1", 1, 300, 400, 500, Accessibility.NONE, null),
                new Locker("tapco1", 2, 200, 300, 400, Accessibility.NONE, null)
            )
        );
        apacheService.registerApache(testApache);
    }

    private void createIncomingReservation(String orderId, String... packageIds) {
        int n = packageIds.length;
        int[] width = new int[n];
        int[] height = new int[n];
        int[] depth = new int[n];
        Arrays.fill(width, 100);
        Arrays.fill(height, 150);
        Arrays.fill(depth, 200);

        CreateLockersReservation clr = new CreateLockersReservation(
                n,
                orderId,
                packageIds,
                width,
                height,
                depth);
        userService.reserveLockers(testApache.id(), clr, OrderType.INCOMING);
    }

    @Test
    @DisplayName("Should open lockers for an existing incoming reservation")
    void testRequestLockers_BatchOperations() {
        // Given
        List<PackageRequest> packages = Arrays.asList(
            new PackageRequest("pkg-1", new DimensionsDto(100, 150, 200)),
            new PackageRequest("pkg-2", new DimensionsDto(100, 150, 200)),
            new PackageRequest("pkg-3", new DimensionsDto(100, 150, 200))
        );
        DeliveryRequest request = new DeliveryRequest("order-batch-1", packages);
        createIncomingReservation("order-batch-1", "pkg-1", "pkg-2", "pkg-3");

        // When
        List<LockerAssignmentResponse> assignments = courierService.requestLockers(testApache.id(), request);

        // Then
        assertNotNull(assignments);
        assertEquals(3, assignments.size());
        
        // Verify order was created
        assertTrue(orderRepository.existsById("order-batch-1"));
        Order order = orderRepository.findById("order-batch-1");
        assertEquals(OrderType.INCOMING, order.type());
        assertEquals(OrderStatus.GOING_TO_APACHE, order.status());
        assertNull(order.deadline()); // Deadline not set until delivery declared
        assertNotNull(order.secretCode());
        
        // Verify all packages were created (batch operation)
        assertTrue(packageRepository.existsById("pkg-1"));
        assertTrue(packageRepository.existsById("pkg-2"));
        assertTrue(packageRepository.existsById("pkg-3"));
    }

    @Test
    @DisplayName("Should throw NotFoundException when incoming reservation does not exist")
    void testRequestLockers_OrderNotFound() {
        List<PackageRequest> packages = Arrays.asList(
            new PackageRequest("pkg-1", new DimensionsDto(100, 150, 200))
        );
        DeliveryRequest request = new DeliveryRequest("order-missing", packages);

        assertThrows(NotFoundException.class, () -> {
            courierService.requestLockers(testApache.id(), request);
        });
    }

    @Test
    @DisplayName("Should throw ConflictException when order is not incoming")
    void testRequestLockers_NotIncomingOrder() {
        orderRepository.save(new Order(
            "order-outgoing-courier",
            OrderType.OUTGOING,
            OrderStatus.GOING_TO_APACHE,
            null,
            "123456"
        ));

        List<PackageRequest> packages = Arrays.asList(
            new PackageRequest("pkg-1", new DimensionsDto(100, 150, 200))
        );
        DeliveryRequest request = new DeliveryRequest("order-outgoing-courier", packages);

        assertThrows(ConflictException.class, () -> {
            courierService.requestLockers(testApache.id(), request);
        });
    }

    @Test
    @DisplayName("Should declare order delivered and set deadline")
    void testDeclareOrderDelivered() {
        // Given
        List<PackageRequest> packages = Arrays.asList(
            new PackageRequest("pkg-delivered", new DimensionsDto(100, 150, 200))
        );
        DeliveryRequest deliveryRequest = new DeliveryRequest("order-delivered", packages);
        createIncomingReservation("order-delivered", "pkg-delivered");
        courierService.requestLockers(testApache.id(), deliveryRequest);

        // When
        OrderRequest orderRequest = new OrderRequest("order-delivered");
        OrderDeadlinesResponse response = courierService.declareOrderDelivered(testApache.id(), orderRequest);

        // Then
        assertNotNull(response);
        assertNotNull(response.deadline());
        
        Order order = orderRepository.findById("order-delivered");
        assertEquals(OrderStatus.WAITING_IN_APACHE, order.status());
        assertNotNull(order.deadline());
    }

    @Test
    @DisplayName("Should throw NotFoundException when declaring non-existent order delivered")
    void testDeclareOrderDelivered_OrderNotFound() {
        // When & Then
        OrderRequest orderRequest = new OrderRequest("non-existent-order");
        assertThrows(NotFoundException.class, () -> {
            courierService.declareOrderDelivered(testApache.id(), orderRequest);
        });
    }

    @Test
    @DisplayName("Should throw ConflictException when declaring non-incoming order delivered")
    void testDeclareOrderDelivered_NotIncomingOrder() {
        // Given - create an outgoing order manually
        orderRepository.save(new de.cyberparcel.apaches.entity.Order(
            "order-outgoing",
            OrderType.OUTGOING,
            OrderStatus.GOING_TO_APACHE,
            null,
            "123456"
        ));

        // When & Then
        OrderRequest orderRequest = new OrderRequest("order-outgoing");
        assertThrows(ConflictException.class, () -> {
            courierService.declareOrderDelivered(testApache.id(), orderRequest);
        });
    }

    @Test
    @DisplayName("Should throw ConflictException when order not in GOING_TO_APACHE status")
    void testDeclareOrderDelivered_WrongStatus() {
        // Given
        List<PackageRequest> packages = Arrays.asList(
            new PackageRequest("pkg-wrong-status", new DimensionsDto(100, 150, 200))
        );
        DeliveryRequest deliveryRequest = new DeliveryRequest("order-wrong-status", packages);
        createIncomingReservation("order-wrong-status", "pkg-wrong-status");
        courierService.requestLockers(testApache.id(), deliveryRequest);
        
        // Declare it delivered once
        OrderRequest orderRequest = new OrderRequest("order-wrong-status");
        courierService.declareOrderDelivered(testApache.id(), orderRequest);

        // When & Then - try to declare it delivered again
        assertThrows(ConflictException.class, () -> {
            courierService.declareOrderDelivered(testApache.id(), orderRequest);
        });
    }

    @Test
    @DisplayName("Should force open lockers for existing order")
    void testForceOpenLockers() {
        // Given
        List<PackageRequest> packages = Arrays.asList(
            new PackageRequest("pkg-force-open", new DimensionsDto(100, 150, 200))
        );
        DeliveryRequest deliveryRequest = new DeliveryRequest("order-force-open", packages);
        createIncomingReservation("order-force-open", "pkg-force-open");
        courierService.requestLockers(testApache.id(), deliveryRequest);

        // When
        OrderRequest orderRequest = new OrderRequest("order-force-open");
        List<LockerAssignmentResponse> assignments = courierService.forceOpenLockers(testApache.id(), orderRequest);

        // Then
        assertNotNull(assignments);
        assertEquals(1, assignments.size());
        assertEquals("pkg-force-open", assignments.get(0).packageId());
        verify(serviceNotification, never()).notifyParcelReturned(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("Should mark uncollected incoming order for return and notify on force open")
    void testForceOpenLockers_UncollectedIncomingOrder() {
        List<PackageRequest> packages = Arrays.asList(
            new PackageRequest("pkg-return", new DimensionsDto(100, 150, 200))
        );
        String orderId = "order-return-notify";
        createIncomingReservation(orderId, "pkg-return");
        courierService.requestLockers(testApache.id(), new DeliveryRequest(orderId, packages));
        courierService.declareOrderDelivered(testApache.id(), new OrderRequest(orderId));

        List<LockerAssignmentResponse> assignments = courierService.forceOpenLockers(
                testApache.id(), new OrderRequest(orderId));

        assertEquals(1, assignments.size());
        Order order = orderRepository.findById(orderId);
        assertEquals(OrderStatus.WAITING_TO_BE_RETURNED_TO_SENDER, order.status());
        verify(serviceNotification).notifyParcelReturned(testApache.id(), orderId, "NOT_COLLECTED");
    }

    @Test
    @DisplayName("Should throw NotFoundException when force opening lockers for non-existent order")
    void testForceOpenLockers_OrderNotFound() {
        // When & Then
        OrderRequest orderRequest = new OrderRequest("non-existent-order");
        assertThrows(NotFoundException.class, () -> {
            courierService.forceOpenLockers(testApache.id(), orderRequest);
        });
    }

    @Test
    @DisplayName("Should handle multiple packages with batch operations efficiently")
    void testRequestLockers_MultiplePackagesBatch() {
        // Given - 10 packages
        List<PackageRequest> packages = Arrays.asList(
            new PackageRequest("pkg-batch-1", new DimensionsDto(100, 150, 200)),
            new PackageRequest("pkg-batch-2", new DimensionsDto(100, 150, 200)),
            new PackageRequest("pkg-batch-3", new DimensionsDto(100, 150, 200))
        );
        DeliveryRequest request = new DeliveryRequest("order-multi-batch", packages);
        createIncomingReservation("order-multi-batch", "pkg-batch-1", "pkg-batch-2", "pkg-batch-3");

        // When
        List<LockerAssignmentResponse> assignments = courierService.requestLockers(testApache.id(), request);

        // Then
        assertEquals(3, assignments.size());
        
        // Verify all packages exist (created via batch)
        for (int i = 1; i <= 3; i++) {
            assertTrue(packageRepository.existsById("pkg-batch-" + i));
        }
    }

    @Test
    @DisplayName("Should throw NotFoundException when apache ID is null in requestLockers")
    void testRequestLockers_NullApacheId() {
        // Given
        List<PackageRequest> packages = Arrays.asList(
            new PackageRequest("pkg-null-test", new DimensionsDto(100, 150, 200))
        );
        DeliveryRequest request = new DeliveryRequest("order-null-apache", packages);

        // When & Then
        assertThrows(NotFoundException.class, () -> {
            courierService.requestLockers(null, request);
        });
    }

    @Test
    @DisplayName("Should throw NullPointerException when delivery request is null")
    void testRequestLockers_NullDeliveryRequest() {
        // When & Then
        assertThrows(NullPointerException.class, () -> {
            courierService.requestLockers(testApache.id(), null);
        });
    }

    @Test
    @DisplayName("Should throw NotFoundException when apache ID is null in declareOrderDelivered")
    void testDeclareOrderDelivered_NullApacheId() {
        // Given
        OrderRequest orderRequest = new OrderRequest("order-test");

        // When & Then
        assertThrows(NotFoundException.class, () -> {
            courierService.declareOrderDelivered(null, orderRequest);
        });
    }

    @Test
    @DisplayName("Should throw NullPointerException when order request is null in declareOrderDelivered")
    void testDeclareOrderDelivered_NullOrderRequest() {
        // When & Then
        assertThrows(NullPointerException.class, () -> {
            courierService.declareOrderDelivered(testApache.id(), null);
        });
    }

    @Test
    @DisplayName("Should throw NotFoundException when apache ID is null in forceOpenLockers")
    void testForceOpenLockers_NullApacheId() {
        // Given
        OrderRequest orderRequest = new OrderRequest("order-test");

        // When & Then
        assertThrows(NotFoundException.class, () -> {
            courierService.forceOpenLockers(null, orderRequest);
        });
    }

    @Test
    @DisplayName("Should throw NullPointerException when order request is null in forceOpenLockers")
    void testForceOpenLockers_NullOrderRequest() {
        // When & Then
        assertThrows(NullPointerException.class, () -> {
            courierService.forceOpenLockers(testApache.id(), null);
        });
    }
}