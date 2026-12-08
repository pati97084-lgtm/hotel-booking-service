package io.github.pati97084.booking.booking;

import java.time.LocalDate;

/**
 * Optional filters for listing bookings. Null fields are ignored.
 */
public record BookingSearchCriteria(
        Long hotelId,
        BookingStatus status,
        String guestEmail,
        LocalDate arrivalFrom,
        LocalDate arrivalTo) {
}
