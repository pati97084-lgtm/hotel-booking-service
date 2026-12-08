package io.github.pati97084.booking.review;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * @param guestEmail must match the booking, so only the guest who stayed can review it
 * @param rating overall score from 1 to 5
 */
public record CreateReviewRequest(
        @NotBlank @Email String guestEmail,
        @NotNull @Min(1) @Max(5) Integer rating,
        @Min(1) @Max(5) Integer cleanliness,
        @Min(1) @Max(5) Integer service,
        @Min(1) @Max(5) Integer location,
        @NotBlank @Size(max = 120) String title,
        @Size(max = 4000) String body) {
}
