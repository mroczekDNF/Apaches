package de.cyberparcel.apaches.controller;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import de.cyberparcel.apaches.client.events.ParcelReadyPayload;
import de.cyberparcel.apaches.client.events.ParcelReturnedPayload;
import de.cyberparcel.apaches.service.OrderEventService;

@RestController
@Profile("local")
@RequestMapping("/internal")
public class OrderEventTestController {

    private static final String USER_ID = "1fbe634c-7ffb-47c9-b3e1-95da86d675e4";
    private static final String ORDER_ID = "ORD-JAVA-009";

    private final OrderEventService orderEventService;

    public OrderEventTestController(OrderEventService orderEventService) {
        this.orderEventService = orderEventService;
    }

    @PostMapping("/test-events")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void sendTestEvents() {
        orderEventService.sendParcelReady(
                USER_ID,
                ORDER_ID,
                new ParcelReadyPayload(
                        "A12",
                        "ul. Krakowska 1, Kraków",
                        "2026-06-20T23:59:00Z"));

        orderEventService.sendParcelReturned(
                USER_ID,
                ORDER_ID,
                new ParcelReturnedPayload(
                        "PKG-789",
                        "NOT_COLLECTED",
                        "2026-06-20T23:59:00Z"));
    }
}
