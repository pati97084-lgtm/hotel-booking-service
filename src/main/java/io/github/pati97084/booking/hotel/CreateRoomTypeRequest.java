package io.github.pati97084.booking.hotel;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CreateRoomTypeRequest(
        @NotBlank @Size(max = 20)
        @Pattern(regexp = "[A-Za-z0-9-]+", message = "may only contain letters, digits and dashes")
        String code,
        @NotBlank @Size(max = 80) String name,
        @Size(max = 500) String description,
        @Min(1) @Max(12) int capacity,
        @Min(1) @Max(2000) int totalRooms,
        @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal baseRate) {
}
