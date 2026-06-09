package de.cyberparcel.apaches.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "cyberparcel.orders")
public record OrdersProperties(
    String baseUrl
) {
    public OrdersProperties {
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "https://team2.cyber-parcel.de";
        }
    }
}
