package io.github.pati97084.booking.booking;

import io.github.pati97084.booking.guest.Guest;
import java.time.LocalDate;
import org.springframework.data.jpa.domain.Specification;

final class BookingSpecifications {

    private BookingSpecifications() {
    }

    static Specification<Booking> matching(BookingSearchCriteria criteria) {
        Specification<Booking> spec = (root, query, cb) -> cb.conjunction();

        if (criteria.hotelId() != null) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("roomType").get("hotel").get("id"), criteria.hotelId()));
        }
        if (criteria.status() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), criteria.status()));
        }
        if (criteria.guestEmail() != null && !criteria.guestEmail().isBlank()) {
            String email = Guest.normalizeEmail(criteria.guestEmail());
            spec = spec.and((root, query, cb) -> cb.equal(root.get("guest").get("email"), email));
        }
        if (criteria.arrivalFrom() != null) {
            spec = spec.and((root, query, cb) ->
                    cb.greaterThanOrEqualTo(root.<LocalDate>get("checkIn"), criteria.arrivalFrom()));
        }
        if (criteria.arrivalTo() != null) {
            spec = spec.and((root, query, cb) ->
                    cb.lessThanOrEqualTo(root.<LocalDate>get("checkIn"), criteria.arrivalTo()));
        }
        return spec;
    }
}
