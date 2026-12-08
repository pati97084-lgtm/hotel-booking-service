package io.github.pati97084.booking.availability;

import io.github.pati97084.booking.common.BusinessRuleException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Validation shared by availability searches, quotes and bookings.
 */
public final class StayDates {

    private StayDates() {
    }

    public static void validate(LocalDate checkIn, LocalDate checkOut, LocalDate today, int maxNights) {
        if (checkIn == null || checkOut == null) {
            throw new BusinessRuleException("checkIn and checkOut are required");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new BusinessRuleException("checkOut must be after checkIn");
        }
        if (checkIn.isBefore(today)) {
            throw new BusinessRuleException("checkIn cannot be in the past");
        }
        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        if (nights > maxNights) {
            throw new BusinessRuleException("Stays are limited to " + maxNights + " nights");
        }
    }
}
