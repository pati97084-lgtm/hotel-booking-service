package io.github.pati97084.booking.hotel;

import java.time.Instant;

public record HotelResponse(Long id, String name, String city, String address, int starRating, Instant createdAt) {

    public static HotelResponse from(Hotel hotel) {
        return new HotelResponse(hotel.getId(), hotel.getName(), hotel.getCity(), hotel.getAddress(),
                hotel.getStarRating(), hotel.getCreatedAt());
    }
}
