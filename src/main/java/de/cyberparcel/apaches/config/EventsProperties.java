package de.cyberparcel.apaches.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "cyberparcel.events")
public record EventsProperties(
    String baseUrl
) {
    public EventsProperties {
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "https://team6.cyber-parcel.de";
        }
    }
}
