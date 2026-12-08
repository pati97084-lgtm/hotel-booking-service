# hotel-booking-service

[![CI](https://github.com/pati97084-lgtm/hotel-booking-service/actions/workflows/ci.yml/badge.svg)](https://github.com/pati97084-lgtm/hotel-booking-service/actions/workflows/ci.yml)

A REST API for hotel reservations. Hotels publish room types with a fixed number
of rooms and a nightly base rate; guests search availability for a date range,
get an itemised price quote and book. Bookings move through a small lifecycle
(pending, confirmed, checked in, checked out, cancelled) with a cancellation
policy applied automatically. After their stay, guests can review the hotel.

## Features

- **Inventory per room type.** Availability is computed per night, so a stay only
  fits if every night has a free room. Checkout day is free for the next guest.
- **No overbooking.** Creating a booking locks the room type row
  (`SELECT ... FOR UPDATE`), so two concurrent requests cannot both take the last room.
- **Night-by-night pricing.** Seasonal rates override the base rate; overlapping
  seasons are allowed and the most recently started one wins. Friday and Saturday
  nights carry a weekend surcharge, long stays get a discount, and tax is added on top.
- **Cancellation policy.** Pending bookings and cancellations made at least 48 hours
  before arrival are free; later cancellations are charged one average night.
- **Verified reviews.** Only checked-out guests can review, once per booking, within
  30 days of check-out, and only with the e-mail address used to book. Hotels get a
  rating summary (average, star distribution, category scores), can reply publicly,
  and moderators can hide reviews without deleting them.
- **Consistent errors.** Every error is an RFC 9457 `application/problem+json` body;
  validation errors list each invalid field.
- Search bookings by hotel, status, guest email and arrival date, with paging.
- OpenAPI docs and Swagger UI, health checks, Docker image and Compose setup.

## Tech stack

Java 21, Spring Boot 3.5 (Web, Data JPA, Validation, Actuator), Hibernate,
Flyway, PostgreSQL (H2 for local runs and tests), springdoc-openapi, JUnit 5,
Mockito, AssertJ, MockMvc.

## Running locally

Requirements: Java 21 and Maven 3.9+.

```bash
mvn spring-boot:run
```

The default profile uses an in-memory H2 database, so no setup is needed.
Swagger UI is at http://localhost:8080/swagger-ui.html.

### With PostgreSQL (Docker Compose)

```bash
docker compose up --build
```

This starts PostgreSQL and the service with the `prod` profile. The database is
configured with `DATABASE_URL`, `DATABASE_USERNAME` and `DATABASE_PASSWORD`.

## API overview

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/hotels` | Register a hotel |
| `GET` | `/api/hotels?city=` | List hotels (paged) |
| `GET` | `/api/hotels/{id}` | Get a hotel |
| `POST` | `/api/hotels/{id}/room-types` | Add a room type |
| `GET` | `/api/hotels/{id}/room-types` | List room types |
| `GET` | `/api/hotels/{id}/availability?checkIn=&checkOut=&guests=` | Rooms and prices for a stay |
| `POST` | `/api/room-types/{id}/seasonal-rates` | Add a seasonal rate |
| `GET` | `/api/room-types/{id}/seasonal-rates` | List seasonal rates |
| `POST` | `/api/room-types/{id}/deactivate` | Stop selling a room type |
| `POST` | `/api/bookings/quote` | Price a stay without booking |
| `POST` | `/api/bookings` | Book a room |
| `GET` | `/api/bookings/{reference}` | Get a booking |
| `GET` | `/api/bookings?hotelId=&status=&guestEmail=&arrivalFrom=&arrivalTo=` | Search bookings |
| `POST` | `/api/bookings/{reference}/confirm` | Confirm |
| `POST` | `/api/bookings/{reference}/cancel` | Cancel (applies the fee policy) |
| `POST` | `/api/bookings/{reference}/check-in` | Check in (from the arrival date) |
| `POST` | `/api/bookings/{reference}/check-out` | Check out |
| `POST` | `/api/bookings/{reference}/review` | Review a completed stay |
| `GET` | `/api/bookings/{reference}/review` | The review for a booking |
| `GET` | `/api/hotels/{id}/reviews?minRating=&sort=NEWEST\|HIGHEST\|LOWEST` | Published reviews |
| `GET` | `/api/hotels/{id}/rating-summary` | Average, distribution, category scores |
| `PUT` | `/api/reviews/{id}/reply` | Hotel's public reply |
| `POST` | `/api/reviews/{id}/hide` | Hide a review (with a reason) |
| `POST` | `/api/reviews/{id}/publish` | Show a hidden review again |

### Example

```bash
# Create a hotel and a room type
curl -s -X POST localhost:8080/api/hotels -H 'Content-Type: application/json' \
  -d '{"name":"Harbor View","city":"Seattle","address":"1 Pier Way","starRating":4}'

curl -s -X POST localhost:8080/api/hotels/1/room-types -H 'Content-Type: application/json' \
  -d '{"code":"KING","name":"Deluxe King","capacity":2,"totalRooms":12,"baseRate":180.00}'

# Check availability and book
curl -s 'localhost:8080/api/hotels/1/availability?checkIn=2027-03-08&checkOut=2027-03-11&guests=2'

curl -s -X POST localhost:8080/api/bookings -H 'Content-Type: application/json' -d '{
  "roomTypeId": 1, "checkIn": "2027-03-08", "checkOut": "2027-03-11", "guests": 2,
  "guest": {"fullName": "Ana Lopez", "email": "ana@example.com"}
}'

# After check-out
curl -s -X POST localhost:8080/api/bookings/BK1A2B3C4D/review -H 'Content-Type: application/json' -d '{
  "guestEmail": "ana@example.com", "rating": 5, "cleanliness": 5, "service": 4,
  "title": "Great view", "body": "Quiet room, friendly staff."
}'
```

Error example:

```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "No Deluxe King rooms available for the selected dates",
  "instance": "/api/bookings"
}
```

## Configuration

| Property | Default | Meaning |
|----------|---------|---------|
| `booking.tax-rate` | `0.12` | Tax on the discounted subtotal |
| `booking.weekend-surcharge` | `0.15` | Uplift on Friday and Saturday nights |
| `booking.long-stay-nights` | `7` | Nights needed for the long-stay discount |
| `booking.long-stay-discount` | `0.10` | Long-stay discount |
| `booking.free-cancellation-hours` | `48` | Free cancellation window before arrival |
| `booking.max-stay-nights` | `30` | Longest bookable stay |
| `reviews.window-days` | `30` | Days after check-out during which a review can be written |

## Project layout

```
src/main/java/io/github/pati97084/booking/
├── hotel/          Hotels, room types, seasonal rates and their API
├── availability/   Night-by-night occupancy and availability search
├── pricing/        Price quotes
├── booking/        Reservations, lifecycle and search
├── review/         Guest reviews, rating summaries and moderation
├── guest/          Guest records
├── common/         Shared exceptions and paging
├── config/         Settings, clock and OpenAPI metadata
└── web/            Error handling
```

## Tests

```bash
mvn verify
```

Unit tests cover pricing, occupancy, date rules, review eligibility and the booking
service; `@WebMvcTest` tests cover the HTTP layer; end-to-end tests run the full
application against H2 with the real Flyway migrations.

## License

[MIT](LICENSE)
