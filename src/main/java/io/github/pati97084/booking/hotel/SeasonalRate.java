package io.github.pati97084.booking.hotel;

import io.github.pati97084.booking.pricing.RatePeriod;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A nightly rate that replaces the room type's base rate between two dates (inclusive),
 * used for high season, events or promotions.
 */
@Entity
@Table(name = "seasonal_rates")
public class SeasonalRate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_type_id", nullable = false)
    private RoomType roomType;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "nightly_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal nightlyRate;

    protected SeasonalRate() {
    }

    public SeasonalRate(RoomType roomType, String name, LocalDate startDate, LocalDate endDate,
                        BigDecimal nightlyRate) {
        this.roomType = roomType;
        this.name = name;
        this.startDate = startDate;
        this.endDate = endDate;
        this.nightlyRate = nightlyRate;
    }

    public RatePeriod toRatePeriod() {
        return new RatePeriod(name, startDate, endDate, nightlyRate);
    }

    public Long getId() {
        return id;
    }

    public RoomType getRoomType() {
        return roomType;
    }

    public String getName() {
        return name;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public BigDecimal getNightlyRate() {
        return nightlyRate;
    }
}
