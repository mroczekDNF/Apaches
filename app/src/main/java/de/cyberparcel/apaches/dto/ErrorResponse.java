package de.cyberparcel.apaches.dto;

public record ErrorResponse(
    String code,
    String message
) {
}
