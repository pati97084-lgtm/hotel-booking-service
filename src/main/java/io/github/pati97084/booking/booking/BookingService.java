package io.github.pati97084.booking.booking;

import io.github.pati97084.booking.availability.OccupancyCalculator;
import io.github.pati97084.booking.availability.StayDates;
import io.github.pati97084.booking.availability.StayPeriod;
import io.github.pati97084.booking.common.BusinessRuleException;
import io.github.pati97084.booking.common.ConflictException;
import io.github.pati97084.booking.common.NotFoundException;
import io.github.pati97084.booking.common.PageResponse;
import io.github.pati97084.booking.config.BookingProperties;
import io.github.pati97084.booking.guest.Guest;
import io.github.pati97084.booking.guest.GuestRepository;
import io.github.pati97084.booking.hotel.RoomType;
import io.github.pati97084.booking.hotel.RoomTypeRepository;
import io.github.pati97084.booking.hotel.SeasonalRate;
import io.github.pati97084.booking.hotel.SeasonalRateRepository;
import io.github.pati97084.booking.pricing.PriceQuote;
import io.github.pati97084.booking.pricing.PricingCalculator;
import io.github.pati97084.booking.pricing.RatePeriod;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates reservations and moves them through their lifecycle.
 */
@Service
public class BookingService {

    /** Standard arrival time, used to measure cancellation notice. */
    static final LocalTime CHECK_IN_TIME = LocalTime.of(15, 0);

    private static final BigDecimal NO_FEE = BigDecimal.ZERO.setScale(2);

    private final BookingRepository bookings;
    private final RoomTypeRepository roomTypes;
    private final SeasonalRateRepository seasonalRates;
    private final GuestRepository guests;
    private final PricingCalculator pricing;
    private final BookingReferenceGenerator referenceGenerator;
    private final BookingProperties properties;
    private final Clock clock;

    public BookingService(BookingRepository bookings, RoomTypeRepository roomTypes,
                          SeasonalRateRepository seasonalRates, GuestRepository guests,
                          PricingCalculator pricing, BookingReferenceGenerator referenceGenerator,
                          BookingProperties properties, Clock clock) {
        this.bookings = bookings;
        this.roomTypes = roomTypes;
        this.seasonalRates = seasonalRates;
        this.guests = guests;
        this.pricing = pricing;
        this.referenceGenerator = referenceGenerator;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PriceQuote quote(QuoteRequest request) {
        RoomType roomType = roomTypes.findById(request.roomTypeId())
                .orElseThrow(() -> new NotFoundException("Room type", request.roomTypeId()));
        StayDates.validate(request.checkIn(), request.checkOut(), today(), properties.maxStayNights());
        return priceStay(roomType, request.checkIn(), request.checkOut());
    }

    /**
     * Books a room. The room type row is locked for the duration of the transaction so two
     * concurrent requests cannot both take the last available room.
     */
    @Transactional
    public BookingResponse create(CreateBookingRequest request) {
        StayDates.validate(request.checkIn(), request.checkOut(), today(), properties.maxStayNights());

        RoomType roomType = roomTypes.findByIdForUpdate(request.roomTypeId())
                .orElseThrow(() -> new NotFoundException("Room type", request.roomTypeId()));
        if (!roomType.isActive()) {
            throw new BusinessRuleException("Room type " + roomType.getCode() + " is no longer bookable");
        }
        if (!roomType.canAccommodate(request.guests())) {
            throw new BusinessRuleException("Room type " + roomType.getCode() + " sleeps at most "
                    + roomType.getCapacity() + " guests");
        }

        List<StayPeriod> stays = bookings.findOverlapping(roomType.getId(), request.checkIn(),
                        request.checkOut(), BookingStatus.HOLDING_INVENTORY).stream()
                .map(booking -> new StayPeriod(booking.getCheckIn(), booking.getCheckOut()))
                .toList();
        if (OccupancyCalculator.peakOccupancy(stays, request.checkIn(), request.checkOut())
                >= roomType.getTotalRooms()) {
            throw new ConflictException("No " + roomType.getName() + " rooms available for the selected dates");
        }

        Guest guest = upsertGuest(request.guest());
        PriceQuote quote = priceStay(roomType, request.checkIn(), request.checkOut());
        Booking booking = new Booking(referenceGenerator.next(), roomType, guest, request.checkIn(),
                request.checkOut(), request.guests(), quote.total(), blankToNull(request.specialRequests()),
                clock.instant());
        return BookingResponse.from(bookings.save(booking));
    }

    @Transactional(readOnly = true)
    public BookingResponse get(String reference) {
        return BookingResponse.from(find(reference));
    }

    @Transactional(readOnly = true)
    public PageResponse<BookingResponse> search(BookingSearchCriteria criteria, Pageable pageable) {
        return PageResponse.from(bookings.findAll(BookingSpecifications.matching(criteria), pageable),
                BookingResponse::from);
    }

    @Transactional
    public BookingResponse confirm(String reference) {
        Booking booking = find(reference);
        booking.transitionTo(BookingStatus.CONFIRMED, clock.instant());
        return BookingResponse.from(booking);
    }

    @Transactional
    public BookingResponse cancel(String reference) {
        Booking booking = find(reference);
        booking.cancel(cancellationFee(booking), clock.instant());
        return BookingResponse.from(booking);
    }

    @Transactional
    public BookingResponse checkIn(String reference) {
        Booking booking = find(reference);
        LocalDate today = today();
        if (today.isBefore(booking.getCheckIn())) {
            throw new BusinessRuleException("Check-in for " + reference + " opens on " + booking.getCheckIn());
        }
        if (!today.isBefore(booking.getCheckOut())) {
            throw new BusinessRuleException("The stay for " + reference + " ended on " + booking.getCheckOut());
        }
        booking.transitionTo(BookingStatus.CHECKED_IN, clock.instant());
        return BookingResponse.from(booking);
    }

    @Transactional
    public BookingResponse checkOut(String reference) {
        Booking booking = find(reference);
        booking.transitionTo(BookingStatus.CHECKED_OUT, clock.instant());
        return BookingResponse.from(booking);
    }

    /**
     * Unconfirmed bookings and cancellations made at least {@code freeCancellationHours}
     * before arrival are free; later cancellations are charged one average night.
     */
    BigDecimal cancellationFee(Booking booking) {
        if (booking.getStatus() == BookingStatus.PENDING) {
            return NO_FEE;
        }
        Instant arrival = booking.getCheckIn().atTime(CHECK_IN_TIME).toInstant(ZoneOffset.UTC);
        Duration notice = Duration.between(clock.instant(), arrival);
        if (notice.toHours() >= properties.freeCancellationHours()) {
            return NO_FEE;
        }
        return booking.getTotalPrice().divide(BigDecimal.valueOf(booking.nights()), 2, RoundingMode.HALF_UP);
    }

    private PriceQuote priceStay(RoomType roomType, LocalDate checkIn, LocalDate checkOut) {
        List<RatePeriod> periods = seasonalRates.findOverlapping(roomType.getId(), checkIn, checkOut.minusDays(1))
                .stream()
                .map(SeasonalRate::toRatePeriod)
                .toList();
        return pricing.quote(roomType.getBaseRate(), periods, checkIn, checkOut);
    }

    private Guest upsertGuest(GuestDetails details) {
        String email = Guest.normalizeEmail(details.email());
        String fullName = details.fullName().strip();
        return guests.findByEmail(email)
                .map(existing -> {
                    existing.updateContact(fullName, details.phone());
                    return existing;
                })
                .orElseGet(() -> guests.save(new Guest(fullName, email, details.phone())));
    }

    private Booking find(String reference) {
        return bookings.findByReference(reference)
                .orElseThrow(() -> new NotFoundException("Booking", reference));
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
