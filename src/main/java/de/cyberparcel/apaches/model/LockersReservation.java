package de.cyberparcel.apaches.model;

import java.time.ZonedDateTime;

import jakarta.validation.constraints.Null;

public record LockersReservation(
                // TODO: fix contract because it returns a deadline when the user reserves
                //       lockers(should when packages arrive to the apache)
                @Null ZonedDateTime deadline, // NULL if this is for an incoming reservation that has not yet arrived
                int count,
                String[] packageId,
                int[] lockerIndex) {
}
