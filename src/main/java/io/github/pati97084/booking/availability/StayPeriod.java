package io.github.pati97084.booking.availability;

import java.time.LocalDate;

/**
 * The nights occupied by a booking: from {@code checkIn} up to, but not including, {@code checkOut}.
 */
public record StayPeriod(LocalDate checkIn, LocalDate checkOut) {

    public boolean coversNight(LocalDate night) {
        return !night.isBefore(checkIn) && night.isBefore(checkOut);
    }
}
