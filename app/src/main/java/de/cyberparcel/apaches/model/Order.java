package de.cyberparcel.apaches.model;

public record Order(String id, 
    OrderStatus status,
    //AS: pickupDeadline to powinien być timestamp - klasa java.time.ZonedDateTime (zoned, ponieważ wiemy gdzie ten czas mierzymy)
    String pickupDeadline
) {
}
