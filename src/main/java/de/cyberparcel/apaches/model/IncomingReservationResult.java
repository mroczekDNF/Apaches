package de.cyberparcel.apaches.model;

import java.util.List;

import de.cyberparcel.apaches.dto.LockerAssignmentResponse;
import de.cyberparcel.apaches.dto.OrderDeadlinesResponse;

public record IncomingReservationResult(
        LockersReservation reservation,
        OrderDeadlinesResponse deadlines,
        List<LockerAssignmentResponse> lockerAssignments) {
}
