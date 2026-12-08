package io.github.pati97084.booking.booking;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record BookingResponse(
        String reference,
        BookingStatus status,
        Long hotelId,
        String hotelName,
        Long roomTypeId,
        String roomTypeName,
        GuestResponse guest,
        LocalDate checkIn,
        LocalDate checkOut,
        int nights,
        int guests,
        BigDecimal totalPrice,
        BigDecimal cancellationFee,
        String specialRequests,
        Instant createdAt,
        Instant updatedAt) {

    public static BookingResponse from(Booking booking) {
        return new BookingResponse(
                booking.getReference(),
                booking.getStatus(),
                booking.getRoomType().getHotel().getId(),
                booking.getRoomType().getHotel().getName(),
                booking.getRoomType().getId(),
                booking.getRoomType().getName(),
                GuestResponse.from(booking.getGuest()),
                booking.getCheckIn(),
                booking.getCheckOut(),
                booking.nights(),
                booking.getGuestCount(),
                booking.getTotalPrice(),
                booking.getCancellationFee(),
                booking.getSpecialRequests(),
                booking.getCreatedAt(),
                booking.getUpdatedAt());
    }
}
