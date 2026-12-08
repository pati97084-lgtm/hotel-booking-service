package io.github.pati97084.booking.review;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ModerationRequest(@NotBlank @Size(max = 300) String reason) {
}
