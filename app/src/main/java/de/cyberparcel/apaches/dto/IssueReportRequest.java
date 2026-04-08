package de.cyberparcel.apaches.dto;

public record IssueReportRequest(
    String orderId,
    String description,
    String reportedAt
) {
}
