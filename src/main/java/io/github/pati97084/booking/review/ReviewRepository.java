package io.github.pati97084.booking.review;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByBookingId(Long bookingId);

    Optional<Review> findByBookingReference(String reference);

    Page<Review> findByHotelIdAndStatusAndRatingGreaterThanEqual(Long hotelId, ReviewStatus status, int minRating,
                                                                 Pageable pageable);

    /** {@code [rating, count]} rows. */
    @Query("""
            select r.rating, count(r) from Review r
             where r.hotel.id = :hotelId and r.status = :status
             group by r.rating
            """)
    List<Object[]> ratingDistribution(@Param("hotelId") Long hotelId, @Param("status") ReviewStatus status);

    /** One row: average cleanliness, service and location scores (null when nobody rated them). */
    @Query("""
            select avg(r.cleanlinessRating), avg(r.serviceRating), avg(r.locationRating) from Review r
             where r.hotel.id = :hotelId and r.status = :status
            """)
    List<Object[]> categoryAverages(@Param("hotelId") Long hotelId, @Param("status") ReviewStatus status);
}
