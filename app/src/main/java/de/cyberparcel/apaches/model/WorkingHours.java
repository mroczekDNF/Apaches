package de.cyberparcel.apaches.model;

public record WorkingHours(
    String apacheId,
    //AS: weekday wymienić na DayOfWeek
    Weekday weekday,
    //AS: openingTime i closingTime powinny być typu java.time.LocalTime
    String openingTime, 
    String closingTime
) {
}
