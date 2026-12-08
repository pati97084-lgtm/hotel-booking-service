package io.github.pati97084.booking;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Runs the whole application against an in-memory database with the real Flyway schema.
 */
@SpringBootTest
@AutoConfigureMockMvc
class BookingFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private final LocalDate checkIn = LocalDate.now(ZoneOffset.UTC).plusDays(30);
    private final LocalDate checkOut = checkIn.plusDays(3);

    private JsonNode postJson(String url, Object body, int expectedStatus) throws Exception {
        MvcResult result = mockMvc.perform(post(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().is(expectedStatus))
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode postEmpty(String url, int expectedStatus) throws Exception {
        MvcResult result = mockMvc.perform(post(url)).andExpect(status().is(expectedStatus)).andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private long createHotelWithRoomType(String hotelName, int totalRooms) throws Exception {
        JsonNode hotel = postJson("/api/hotels",
                Map.of("name", hotelName, "city", "Portland", "address", "12 River St", "starRating", 3), 201);
        JsonNode roomType = postJson("/api/hotels/" + hotel.get("id").asLong() + "/room-types",
                Map.of("code", "std", "name", "Standard Queen", "capacity", 2, "totalRooms", totalRooms,
                        "baseRate", 120.00), 201);
        return roomType.get("id").asLong();
    }

    private Map<String, Object> bookingRequest(long roomTypeId, String email) {
        return Map.of(
                "roomTypeId", roomTypeId,
                "checkIn", checkIn,
                "checkOut", checkOut,
                "guests", 2,
                "guest", Map.of("fullName", "Sam Carter", "email", email));
    }

    @Test
    void bookConfirmAndCancelReleasesTheRoom() throws Exception {
        long roomTypeId = createHotelWithRoomType("River Inn", 1);
        long hotelId = objectMapper.readTree(mockMvc.perform(get("/api/room-types/" + roomTypeId + "/seasonal-rates"))
                .andReturn().getResponse().getContentAsString()).isArray() ? findHotelId("River Inn") : -1;

        mockMvc.perform(get("/api/hotels/" + hotelId + "/availability")
                        .param("checkIn", checkIn.toString()).param("checkOut", checkOut.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roomTypes[0].availableRooms").value(1));

        JsonNode booking = postJson("/api/bookings", bookingRequest(roomTypeId, "sam@example.com"), 201);
        String reference = booking.get("reference").asText();
        org.assertj.core.api.Assertions.assertThat(booking.get("status").asText()).isEqualTo("PENDING");

        mockMvc.perform(get("/api/hotels/" + hotelId + "/availability")
                        .param("checkIn", checkIn.toString()).param("checkOut", checkOut.toString()))
                .andExpect(jsonPath("$.roomTypes[0].availableRooms").value(0));

        postJson("/api/bookings", bookingRequest(roomTypeId, "other@example.com"), 409);

        JsonNode confirmed = postEmpty("/api/bookings/" + reference + "/confirm", 200);
        org.assertj.core.api.Assertions.assertThat(confirmed.get("status").asText()).isEqualTo("CONFIRMED");

        JsonNode cancelled = postEmpty("/api/bookings/" + reference + "/cancel", 200);
        org.assertj.core.api.Assertions.assertThat(cancelled.get("status").asText()).isEqualTo("CANCELLED");
        org.assertj.core.api.Assertions.assertThat(cancelled.get("cancellationFee").decimalValue())
                .isEqualByComparingTo("0.00");

        mockMvc.perform(get("/api/hotels/" + hotelId + "/availability")
                        .param("checkIn", checkIn.toString()).param("checkOut", checkOut.toString()))
                .andExpect(jsonPath("$.roomTypes[0].availableRooms").value(1));

        mockMvc.perform(get("/api/bookings").param("guestEmail", "SAM@example.com").param("hotelId", String.valueOf(hotelId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].reference").value(reference));
    }

    @Test
    void seasonalRateIsUsedInQuotes() throws Exception {
        long roomTypeId = createHotelWithRoomType("Lakeside Lodge", 3);
        postJson("/api/room-types/" + roomTypeId + "/seasonal-rates",
                Map.of("name", "Peak season", "startDate", checkIn, "endDate", checkOut, "nightlyRate", 200.00), 201);

        mockMvc.perform(post("/api/bookings/quote")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("roomTypeId", roomTypeId, "checkIn", checkIn, "checkOut", checkOut))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nights").value(3))
                .andExpect(jsonPath("$.nightlyRates[0].description", startsWith("Peak season")));
    }

    @Test
    void duplicateRoomTypeCodeIsRejected() throws Exception {
        JsonNode hotel = postJson("/api/hotels",
                Map.of("name", "Hilltop", "city", "Boise", "address", "3 Summit Rd", "starRating", 2), 201);
        Map<String, Object> roomType = Map.of("code", "DBL", "name", "Double", "capacity", 2, "totalRooms", 4,
                "baseRate", 90.00);

        postJson("/api/hotels/" + hotel.get("id").asLong() + "/room-types", roomType, 201);
        postJson("/api/hotels/" + hotel.get("id").asLong() + "/room-types", roomType, 409);
    }

    @Test
    void bookingInThePastIsRejected() throws Exception {
        long roomTypeId = createHotelWithRoomType("Old Town Rooms", 2);
        Map<String, Object> request = Map.of(
                "roomTypeId", roomTypeId,
                "checkIn", LocalDate.now(ZoneOffset.UTC).minusDays(2),
                "checkOut", LocalDate.now(ZoneOffset.UTC).plusDays(1),
                "guests", 1,
                "guest", Map.of("fullName", "Sam Carter", "email", "sam@example.com"));

        postJson("/api/bookings", request, 422);
    }

    @Test
    void healthAndApiDocsAreExposed() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Hotel Booking API"));
    }

    private long findHotelId(String name) throws Exception {
        JsonNode page = objectMapper.readTree(mockMvc.perform(get("/api/hotels").param("city", "Portland")
                        .param("size", "100"))
                .andReturn().getResponse().getContentAsString());
        for (JsonNode hotel : page.get("content")) {
            if (hotel.get("name").asText().equals(name)) {
                return hotel.get("id").asLong();
            }
        }
        throw new IllegalStateException("Hotel " + name + " not found");
    }
}
