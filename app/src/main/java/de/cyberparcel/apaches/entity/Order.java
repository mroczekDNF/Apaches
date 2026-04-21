package de.cyberparcel.apaches.entity;

import java.time.ZonedDateTime;

public record Order(String id, 
    OrderStatus status,
    ZonedDateTime pickupDeadline
) {
}
