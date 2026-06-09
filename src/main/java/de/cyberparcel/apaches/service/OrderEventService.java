package de.cyberparcel.apaches.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import de.cyberparcel.apaches.client.events.OrderEventRequest;
import de.cyberparcel.apaches.client.events.ParcelReadyPayload;
import de.cyberparcel.apaches.client.events.ParcelReturnedPayload;

@Service
public class OrderEventService {

    private static final String EVENTS_PATH = "/events";
    private static final String PARCEL_READY = "PARCEL_READY";
    private static final String PARCEL_RETURNED = "PARCEL_RETURNED";

    private static final Logger logger = LoggerFactory.getLogger(OrderEventService.class);

    private final RestClient eventsRestClient;
    private final ObjectMapper objectMapper;

    public OrderEventService(
            @Qualifier("eventsRestClient") RestClient eventsRestClient,
            ObjectMapper objectMapper) {
        this.eventsRestClient = eventsRestClient;
        this.objectMapper = objectMapper;
    }

    public void sendParcelReady(String userId, String orderId, ParcelReadyPayload payload) {
        logger.info("Sending {} for order {} and user {}", PARCEL_READY, orderId, userId);
        sendEvent(new OrderEventRequest<>(PARCEL_READY, userId, orderId, payload));
    }

    public void sendParcelReturned(String userId, String orderId, ParcelReturnedPayload payload) {
        logger.info("Sending {} for order {} and user {}", PARCEL_RETURNED, orderId, userId);
        sendEvent(new OrderEventRequest<>(PARCEL_RETURNED, userId, orderId, payload));
    }

    public void sendUserInfoEvent(String orderId) {
    }

    private void sendEvent(OrderEventRequest<?> event) {
        try {
            String json = objectMapper.writeValueAsString(event);
            logger.debug("Event payload: {}", json);
            eventsRestClient.post()
                    .uri(EVENTS_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(json)
                    .retrieve()
                    .toBodilessEntity();
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not serialize event payload", ex);
        }
    }
}
