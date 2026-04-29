package de.cyberparcel.apaches.model;

public record CreateLockersReservation(
        int count,
        String orderId,
        String[] packageId,
        int[] widthMm,
        int[] heightMm,
        int[] depthMm) {
}
