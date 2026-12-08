package io.github.pati97084.booking.hotel;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/room-types")
@Tag(name = "Room types", description = "Seasonal pricing and room type lifecycle")
public class RoomTypeController {

    private final HotelService hotelService;

    public RoomTypeController(HotelService hotelService) {
        this.hotelService = hotelService;
    }

    @PostMapping("/{roomTypeId}/seasonal-rates")
    @Operation(summary = "Add a seasonal nightly rate")
    public ResponseEntity<SeasonalRateResponse> addSeasonalRate(@PathVariable Long roomTypeId,
                                                                @Valid @RequestBody CreateSeasonalRateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(hotelService.addSeasonalRate(roomTypeId, request));
    }

    @GetMapping("/{roomTypeId}/seasonal-rates")
    @Operation(summary = "List seasonal rates of a room type")
    public List<SeasonalRateResponse> listSeasonalRates(@PathVariable Long roomTypeId) {
        return hotelService.listSeasonalRates(roomTypeId);
    }

    @PostMapping("/{roomTypeId}/deactivate")
    @Operation(summary = "Stop selling a room type")
    public RoomTypeResponse deactivate(@PathVariable Long roomTypeId) {
        return hotelService.deactivateRoomType(roomTypeId);
    }
}
