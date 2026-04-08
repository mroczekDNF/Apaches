package de.cyberparcel.apaches.dto;

import java.util.List;

public record DeliveryRequest(
    String orderId,
    List<PackageDto> packages
) { 
}
