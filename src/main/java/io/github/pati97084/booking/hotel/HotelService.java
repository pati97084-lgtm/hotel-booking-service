package io.github.pati97084.booking.hotel;

import io.github.pati97084.booking.common.BusinessRuleException;
import io.github.pati97084.booking.common.ConflictException;
import io.github.pati97084.booking.common.NotFoundException;
import io.github.pati97084.booking.common.PageResponse;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages the hotel catalogue: hotels, their room types and seasonal pricing.
 */
@Service
@Transactional
public class HotelService {

    private final HotelRepository hotels;
    private final RoomTypeRepository roomTypes;
    private final SeasonalRateRepository seasonalRates;

    public HotelService(HotelRepository hotels, RoomTypeRepository roomTypes, SeasonalRateRepository seasonalRates) {
        this.hotels = hotels;
        this.roomTypes = roomTypes;
        this.seasonalRates = seasonalRates;
    }

    public HotelResponse createHotel(CreateHotelRequest request) {
        Hotel hotel = new Hotel(request.name().strip(), request.city().strip(), request.address().strip(),
                request.starRating());
        return HotelResponse.from(hotels.save(hotel));
    }

    @Transactional(readOnly = true)
    public PageResponse<HotelResponse> listHotels(String city, Pageable pageable) {
        Page<Hotel> page = city == null || city.isBlank()
                ? hotels.findAll(pageable)
                : hotels.findByCityIgnoreCase(city.strip(), pageable);
        return PageResponse.from(page, HotelResponse::from);
    }

    @Transactional(readOnly = true)
    public HotelResponse getHotel(Long hotelId) {
        return HotelResponse.from(findHotel(hotelId));
    }

    public RoomTypeResponse addRoomType(Long hotelId, CreateRoomTypeRequest request) {
        Hotel hotel = findHotel(hotelId);
        String code = request.code().strip().toUpperCase(Locale.ROOT);
        if (roomTypes.existsByHotelIdAndCodeIgnoreCase(hotelId, code)) {
            throw new ConflictException("Room type " + code + " already exists in hotel " + hotelId);
        }
        RoomType roomType = new RoomType(hotel, code, request.name().strip(), request.description(),
                request.capacity(), request.totalRooms(), request.baseRate());
        return RoomTypeResponse.from(roomTypes.save(roomType));
    }

    @Transactional(readOnly = true)
    public List<RoomTypeResponse> listRoomTypes(Long hotelId) {
        findHotel(hotelId);
        return roomTypes.findByHotelIdOrderByBaseRateAsc(hotelId).stream()
                .map(RoomTypeResponse::from)
                .toList();
    }

    /**
     * Stops a room type from being offered for new bookings. Existing bookings are kept.
     */
    public RoomTypeResponse deactivateRoomType(Long roomTypeId) {
        RoomType roomType = findRoomType(roomTypeId);
        roomType.deactivate();
        return RoomTypeResponse.from(roomType);
    }

    /**
     * Adds a seasonal rate. Periods may overlap: for any night the period that started
     * most recently wins, which allows short events on top of a longer season.
     */
    public SeasonalRateResponse addSeasonalRate(Long roomTypeId, CreateSeasonalRateRequest request) {
        RoomType roomType = findRoomType(roomTypeId);
        if (request.endDate().isBefore(request.startDate())) {
            throw new BusinessRuleException("endDate must not be before startDate");
        }
        SeasonalRate rate = new SeasonalRate(roomType, request.name().strip(), request.startDate(),
                request.endDate(), request.nightlyRate());
        return SeasonalRateResponse.from(seasonalRates.save(rate));
    }

    @Transactional(readOnly = true)
    public List<SeasonalRateResponse> listSeasonalRates(Long roomTypeId) {
        findRoomType(roomTypeId);
        return seasonalRates.findByRoomTypeIdOrderByStartDateAsc(roomTypeId).stream()
                .map(SeasonalRateResponse::from)
                .toList();
    }

    private Hotel findHotel(Long hotelId) {
        return hotels.findById(hotelId).orElseThrow(() -> new NotFoundException("Hotel", hotelId));
    }

    private RoomType findRoomType(Long roomTypeId) {
        return roomTypes.findById(roomTypeId).orElseThrow(() -> new NotFoundException("Room type", roomTypeId));
    }
}
