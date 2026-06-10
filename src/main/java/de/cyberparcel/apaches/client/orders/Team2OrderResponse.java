package de.cyberparcel.apaches.client.orders;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record Team2OrderResponse(
    String id,
    String senderId,
    String receiverId,
    String sourceApachId,
    String destApachId,
    String status,
    Instant createdAt,
    Instant updatedAt,
    List<Team2PackageResponse> packages
) {
}
