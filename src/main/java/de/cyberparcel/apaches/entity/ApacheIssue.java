package de.cyberparcel.apaches.entity;

import java.time.ZonedDateTime;

public record ApacheIssue(
    String id,
    String apacheId,
    String description,
    ZonedDateTime reportedAt
) {
}