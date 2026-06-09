package de.cyberparcel.apaches.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import de.cyberparcel.apaches.client.events.ParcelReadyPayload;
import de.cyberparcel.apaches.client.events.ParcelReturnedPayload;

@Component
@ConditionalOnProperty(name = "cyberparcel.events.send-on-startup", havingValue = "true")
public class OrderEventStartupSender implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(OrderEventStartupSender.class);

    private static final String USER_ID = "1fbe634c-7ffb-47c9-b3e1-95da86d675e4";
    private static final String ORDER_ID = "ORD-JAVA-009";

    private final OrderEventService orderEventService;

    public OrderEventStartupSender(OrderEventService orderEventService) {
        this.orderEventService = orderEventService;
    }

    @Override
    public void run(ApplicationArguments args) {
        logger.info("Sending {} events via OrderEventService on startup", ORDER_ID);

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

        logger.info("Startup event send completed for {}", ORDER_ID);
    }
}
