package io.github.pati97084.booking.hotel;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SeasonalRateResponse(
        Long id,
        Long roomTypeId,
        String name,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal nightlyRate) {

    public static SeasonalRateResponse from(SeasonalRate rate) {
        return new SeasonalRateResponse(rate.getId(), rate.getRoomType().getId(), rate.getName(),
                rate.getStartDate(), rate.getEndDate(), rate.getNightlyRate());
    }
}
