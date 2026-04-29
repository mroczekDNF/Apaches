package de.cyberparcel.apaches.entity;

public enum OrderStatus {
    GOING_TO_APACHE,
    WAITING_IN_APACHE,
    PICKED_UP_BY_USER,
    PICKED_UP_BY_COURIER,
    WAITING_TO_BE_RETURNED_TO_SENDER,
    RETURNED_TO_SENDER,
    CANCELLED
}
