package io.github.pati97084.booking.availability;

import java.time.LocalDate;
import java.util.List;

public record AvailabilityResponse(
        Long hotelId,
        String hotelName,
        LocalDate checkIn,
        LocalDate checkOut,
        int nights,
        int guests,
        List<RoomTypeAvailability> roomTypes) {

    public AvailabilityResponse {
        roomTypes = List.copyOf(roomTypes);
    }
}
