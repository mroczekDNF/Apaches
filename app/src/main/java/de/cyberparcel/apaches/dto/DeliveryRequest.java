package de.cyberparcel.apaches.dto;

import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record DeliveryRequest(
    String orderId,
    List<PackageRequest> packages
) { 
}
