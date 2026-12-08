package io.github.pati97084.booking.booking;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record QuoteRequest(@NotNull Long roomTypeId, @NotNull LocalDate checkIn, @NotNull LocalDate checkOut) {
}
