package io.github.pati97084.booking.hotel;

import io.github.pati97084.booking.availability.AvailabilityResponse;
import io.github.pati97084.booking.availability.AvailabilityService;
import io.github.pati97084.booking.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/hotels")
@Tag(name = "Hotels", description = "Hotel catalogue, room types and availability search")
public class HotelController {

    private final HotelService hotelService;
    private final AvailabilityService availabilityService;

    public HotelController(HotelService hotelService, AvailabilityService availabilityService) {
        this.hotelService = hotelService;
        this.availabilityService = availabilityService;
    }

    @PostMapping
    @Operation(summary = "Register a hotel")
    public ResponseEntity<HotelResponse> create(@Valid @RequestBody CreateHotelRequest request) {
        HotelResponse hotel = hotelService.createHotel(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(hotel.id())
                .toUri();
        return ResponseEntity.created(location).body(hotel);
    }

    @GetMapping
    @Operation(summary = "List hotels, optionally filtered by city")
    public PageResponse<HotelResponse> list(@RequestParam(required = false) String city,
                                            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return hotelService.listHotels(city, pageable);
    }

    @GetMapping("/{hotelId}")
    @Operation(summary = "Get a hotel")
    public HotelResponse get(@PathVariable Long hotelId) {
        return hotelService.getHotel(hotelId);
    }

    @PostMapping("/{hotelId}/room-types")
    @Operation(summary = "Add a room type to a hotel")
    public ResponseEntity<RoomTypeResponse> addRoomType(@PathVariable Long hotelId,
                                                        @Valid @RequestBody CreateRoomTypeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(hotelService.addRoomType(hotelId, request));
    }

    @GetMapping("/{hotelId}/room-types")
    @Operation(summary = "List a hotel's room types, cheapest first")
    public List<RoomTypeResponse> listRoomTypes(@PathVariable Long hotelId) {
        return hotelService.listRoomTypes(hotelId);
    }

    @GetMapping("/{hotelId}/availability")
    @Operation(summary = "Search rooms and prices for a stay")
    public AvailabilityResponse availability(
            @PathVariable Long hotelId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
            @RequestParam(defaultValue = "1") int guests) {
        return availabilityService.search(hotelId, checkIn, checkOut, guests);
    }
}
