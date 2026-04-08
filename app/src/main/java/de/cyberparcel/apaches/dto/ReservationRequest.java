package de.cyberparcel.apaches.dto;

import java.util.List;

public record ReservationRequest(
    OrderDto order,
    List<PackageDto> packages
) {
} 