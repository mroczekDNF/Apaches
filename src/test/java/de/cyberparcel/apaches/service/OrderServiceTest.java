package de.cyberparcel.apaches.service;

// Tests were written by Copilot

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import de.cyberparcel.apaches.entity.Apache;
import de.cyberparcel.apaches.entity.Accessibility;
import de.cyberparcel.apaches.entity.Locker;
import de.cyberparcel.apaches.entity.WorkingHoursModel;
import de.cyberparcel.apaches.entity.Order;
import de.cyberparcel.apaches.entity.OrderStatus;
import de.cyberparcel.apaches.model.OrderType;
import de.cyberparcel.apaches.repository.ApacheRepository;
import de.cyberparcel.apaches.repository.OrderRepository;

import java.time.ZonedDateTime;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("OrderService Tests")
@Transactional
class OrderServiceTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private ApacheService apacheService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ApacheRepository apacheRepository;

    private Apache testApache;

    @BeforeEach
    void setUp() {
        var lockers = Arrays.asList(
            new Locker("tapo01", 0, 200, 300, 400, Accessibility.NONE, null),
            new Locker("tapo01", 1, 200, 300, 400, Accessibility.NONE, null),
            new Locker("tapo01", 2, 200, 300, 400, Accessibility.NONE, null)
        );
        testApache = new Apache(
            "tapo01",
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
    @DisplayName("Should add order successfully")
    void testAddOrder_Success() {
        orderService.addOrder(
            "order-001",
            OrderType.INCOMING,
            null,
            "123456"
        );

        assertTrue(orderRepository.existsById("order-001"));
        Order order = orderRepository.findById("order-001");
        assertEquals(OrderStatus.GOING_TO_APACHE, order.status());
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when orderId is null")
    void testAddOrder_NullOrderId() {
        assertThrows(IllegalArgumentException.class, () ->
            orderService.addOrder(null, OrderType.INCOMING, null, "123456")
        );
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when orderId is empty")
    void testAddOrder_EmptyOrderId() {
        assertThrows(IllegalArgumentException.class, () ->
            orderService.addOrder("", OrderType.INCOMING, null, "123456")
        );
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when secretCode is null")
    void testAddOrder_NullSecretCode() {
        assertThrows(IllegalArgumentException.class, () ->
            orderService.addOrder("order-002", OrderType.INCOMING, null, null)
        );
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when secretCode is empty")
    void testAddOrder_EmptySecretCode() {
        assertThrows(IllegalArgumentException.class, () ->
            orderService.addOrder("order-003", OrderType.INCOMING, null, "")
        );
    }

    @Test
    @DisplayName("Should get order by ID")
    void testGetOrder() {
        orderService.addOrder(
            "order-004",
            OrderType.OUTGOING,
            ZonedDateTime.now().plusDays(7),
            "654321"
        );

        Order order = orderService.getOrder("order-004");

        assertNotNull(order);
        assertEquals("order-004", order.id());
        assertEquals(OrderType.OUTGOING, order.type());
        assertEquals("654321", order.secretCode());
    }

    @Test
    @DisplayName("Should check if order exists")
    void testOrderExists() {
        orderService.addOrder(
            "order-005",
            OrderType.INCOMING,
            null,
            "123456"
        );

        assertTrue(orderService.orderExists("order-005"));
        assertFalse(orderService.orderExists("non-existent"));
    }

    @Test
    @DisplayName("Should update order status")
    void testSetOrderStatus() {
        orderService.addOrder(
            "order-006",
            OrderType.INCOMING,
            null,
            "123456"
        );

        orderService.setOrderStatus("order-006", OrderStatus.PICKED_UP_BY_USER);

        Order order = orderRepository.findById("order-006");
        assertEquals(OrderStatus.PICKED_UP_BY_USER, order.status());
    }

    @Test
    @DisplayName("Should delete order")
    void testDeleteOrder() {
        orderService.addOrder(
            "order-007",
            OrderType.INCOMING,
            null,
            "123456"
        );

        assertTrue(orderRepository.existsById("order-007"));

        orderService.deleteOrder("order-007");

        assertFalse(orderRepository.existsById("order-007"));
    }
}
