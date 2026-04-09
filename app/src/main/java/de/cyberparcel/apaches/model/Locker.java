package de.cyberparcel.apaches.model;

public record Locker(
    String apacheId, 
    int index, 
    float width, 
    float height, 
    float depth, 
    boolean isAccessible, 
    String packageId
) {
}
