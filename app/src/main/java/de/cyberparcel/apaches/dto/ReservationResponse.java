package de.cyberparcel.apaches.dto;

import java.util.List;

public record ReservationResponse(
    OrderDeadlineDto orderDeadlines,
    List<LockerAssignmentDto> lockerAssignments
) { 
}
