package io.github.pati97084.booking.hotel;

import java.math.BigDecimal;

public record RoomTypeResponse(
        Long id,
        Long hotelId,
        String code,
        String name,
        String description,
        int capacity,
        int totalRooms,
        BigDecimal baseRate,
        boolean active) {

    public static RoomTypeResponse from(RoomType roomType) {
        return new RoomTypeResponse(roomType.getId(), roomType.getHotel().getId(), roomType.getCode(),
                roomType.getName(), roomType.getDescription(), roomType.getCapacity(),
                roomType.getTotalRooms(), roomType.getBaseRate(), roomType.isActive());
    }
}
