package de.cyberparcel.apaches.client.events;

public record OrderEventRequest<T>(
    String eventType,
    String userId,
    String orderId,
    T payload
) {
}
