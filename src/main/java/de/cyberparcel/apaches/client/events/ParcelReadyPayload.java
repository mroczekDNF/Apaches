package de.cyberparcel.apaches.client.events;

public record ParcelReadyPayload(
    String lockerCode,
    String lockerAddress,
    String expiresAt
) {
}
