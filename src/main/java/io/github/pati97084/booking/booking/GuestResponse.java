package io.github.pati97084.booking.booking;

import io.github.pati97084.booking.guest.Guest;

public record GuestResponse(Long id, String fullName, String email, String phone) {

    public static GuestResponse from(Guest guest) {
        return new GuestResponse(guest.getId(), guest.getFullName(), guest.getEmail(), guest.getPhone());
    }
}
