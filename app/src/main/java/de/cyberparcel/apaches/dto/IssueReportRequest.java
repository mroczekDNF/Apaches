package de.cyberparcel.apaches.dto;

import java.time.ZonedDateTime;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record IssueReportRequest(
    String orderId,
    String description,
    ZonedDateTime reportedAt
) {
}
