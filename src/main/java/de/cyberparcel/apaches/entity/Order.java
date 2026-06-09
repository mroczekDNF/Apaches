package de.cyberparcel.apaches.entity;

import java.time.ZonedDateTime;

import de.cyberparcel.apaches.model.OrderType;

public record Order(String id,
        OrderType type,
        OrderStatus status,
        // For INCOMING orders, this is the deadline for the parcel to be picked up by
        //     the user. It may be null until the parcel is delivered to the apache.
        // For OUTGOING orders, this is the deadline for the parcel to be dropped off by
        //     the user.
        ZonedDateTime deadline,
        String secretCode) {
}
