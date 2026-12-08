package io.github.pati97084.booking.availability;

import io.github.pati97084.booking.booking.Booking;
import io.github.pati97084.booking.booking.BookingRepository;
import io.github.pati97084.booking.booking.BookingStatus;
import io.github.pati97084.booking.common.BusinessRuleException;
import io.github.pati97084.booking.common.NotFoundException;
import io.github.pati97084.booking.config.BookingProperties;
import io.github.pati97084.booking.hotel.Hotel;
import io.github.pati97084.booking.hotel.HotelRepository;
import io.github.pati97084.booking.hotel.RoomType;
import io.github.pati97084.booking.hotel.RoomTypeRepository;
import io.github.pati97084.booking.hotel.SeasonalRate;
import io.github.pati97084.booking.hotel.SeasonalRateRepository;
import io.github.pati97084.booking.pricing.PriceQuote;
import io.github.pati97084.booking.pricing.PricingCalculator;
import io.github.pati97084.booking.pricing.RatePeriod;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Answers "what can I book at this hotel for these dates?" with live inventory and prices.
 */
@Service
@Transactional(readOnly = true)
public class AvailabilityService {

    private final HotelRepository hotels;
    private final RoomTypeRepository roomTypes;
    private final SeasonalRateRepository seasonalRates;
    private final BookingRepository bookings;
    private final PricingCalculator pricing;
    private final BookingProperties properties;
    private final Clock clock;

    public AvailabilityService(HotelRepository hotels, RoomTypeRepository roomTypes,
                               SeasonalRateRepository seasonalRates, BookingRepository bookings,
                               PricingCalculator pricing, BookingProperties properties, Clock clock) {
        this.hotels = hotels;
        this.roomTypes = roomTypes;
        this.seasonalRates = seasonalRates;
        this.bookings = bookings;
        this.pricing = pricing;
        this.properties = properties;
        this.clock = clock;
    }

    public AvailabilityResponse search(Long hotelId, LocalDate checkIn, LocalDate checkOut, int guests) {
        Hotel hotel = hotels.findById(hotelId).orElseThrow(() -> new NotFoundException("Hotel", hotelId));
        StayDates.validate(checkIn, checkOut, LocalDate.now(clock), properties.maxStayNights());
        if (guests < 1) {
            throw new BusinessRuleException("guests must be at least 1");
        }

        Map<Long, List<StayPeriod>> staysByRoomType = bookings
                .findOverlappingForHotel(hotelId, checkIn, checkOut, BookingStatus.HOLDING_INVENTORY)
                .stream()
                .collect(Collectors.groupingBy(
                        booking -> booking.getRoomType().getId(),
                        Collectors.mapping(AvailabilityService::toStay, Collectors.toList())));

        List<RoomTypeAvailability> results = roomTypes.findByHotelIdAndActiveTrueOrderByBaseRateAsc(hotelId)
                .stream()
                .filter(roomType -> roomType.canAccommodate(guests))
                .map(roomType -> availabilityOf(roomType,
                        staysByRoomType.getOrDefault(roomType.getId(), List.of()), checkIn, checkOut))
                .toList();

        int nights = (int) ChronoUnit.DAYS.between(checkIn, checkOut);
        return new AvailabilityResponse(hotel.getId(), hotel.getName(), checkIn, checkOut, nights, guests, results);
    }

    /** Seasonal rates relevant to the nights from {@code checkIn} to the night before {@code checkOut}. */
    public List<RatePeriod> ratePeriods(Long roomTypeId, LocalDate checkIn, LocalDate checkOut) {
        return seasonalRates.findOverlapping(roomTypeId, checkIn, checkOut.minusDays(1)).stream()
                .map(SeasonalRate::toRatePeriod)
                .toList();
    }

    private RoomTypeAvailability availabilityOf(RoomType roomType, List<StayPeriod> stays,
                                                LocalDate checkIn, LocalDate checkOut) {
        int peak = OccupancyCalculator.peakOccupancy(stays, checkIn, checkOut);
        int available = Math.max(0, roomType.getTotalRooms() - peak);
        PriceQuote quote = pricing.quote(roomType.getBaseRate(),
                ratePeriods(roomType.getId(), checkIn, checkOut), checkIn, checkOut);
        return new RoomTypeAvailability(roomType.getId(), roomType.getCode(), roomType.getName(),
                roomType.getCapacity(), available, quote);
    }

    private static StayPeriod toStay(Booking booking) {
        return new StayPeriod(booking.getCheckIn(), booking.getCheckOut());
    }
}
