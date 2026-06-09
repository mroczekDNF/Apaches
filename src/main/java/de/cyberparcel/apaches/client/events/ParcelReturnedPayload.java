package de.cyberparcel.apaches.client.events;

public record ParcelReturnedPayload(
    String parcelId,
    String reason,
    String returnDeadline
) {
}
