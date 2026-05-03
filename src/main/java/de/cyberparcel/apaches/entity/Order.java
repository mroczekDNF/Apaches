package de.cyberparcel.apaches.entity;

import java.time.ZonedDateTime;

import de.cyberparcel.apaches.model.OrderType;

public record Order(String id, 
    OrderType type,
    OrderStatus status,
    ZonedDateTime pickupDeadline
) {
}
