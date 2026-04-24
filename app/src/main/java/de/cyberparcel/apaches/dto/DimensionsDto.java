package de.cyberparcel.apaches.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record DimensionsDto(
    int heightMm,
    int widthMm,
    int depthMm
) {
} 
