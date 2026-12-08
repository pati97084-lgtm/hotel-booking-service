package io.github.pati97084.booking.availability;

import io.github.pati97084.booking.pricing.PriceQuote;

public record RoomTypeAvailability(
        Long roomTypeId,
        String code,
        String name,
        int capacity,
        int availableRooms,
        PriceQuote quote) {

    public boolean isAvailable() {
        return availableRooms > 0;
    }
}
