package de.cyberparcel.apaches.dto;

public record PickupRequest(
    String orderId,
    String secretCode
) {
}
