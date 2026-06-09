package de.cyberparcel.apaches.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record PickupOrSendRequest(
    String orderId,
    SecretCodeDto secretCode
) {
}
