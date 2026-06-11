package de.cyberparcel.apaches.model;

import java.time.LocalDateTime;

public record HourlyRequestStatistics(
    LocalDateTime snapshotTimestamp,
    long successfulRequests,
    long failedRequests,
    long totalRequests,
    double successRate
) {}