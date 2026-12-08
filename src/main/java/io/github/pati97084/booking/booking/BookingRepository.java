package io.github.pati97084.booking.booking;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {

    Optional<Booking> findByReference(String reference);

    boolean existsByReference(String reference);

    /** Bookings of one room type in the given statuses that share at least one night with the range. */
    @Query("""
            select b from Booking b
            where b.roomType.id = :roomTypeId
              and b.status in :statuses
              and b.checkIn < :checkOut
              and b.checkOut > :checkIn
            """)
    List<Booking> findOverlapping(@Param("roomTypeId") Long roomTypeId,
                                  @Param("checkIn") LocalDate checkIn,
                                  @Param("checkOut") LocalDate checkOut,
                                  @Param("statuses") Collection<BookingStatus> statuses);

    /** Same as {@link #findOverlapping} but across every room type of a hotel. */
    @Query("""
            select b from Booking b
            join fetch b.roomType rt
            where rt.hotel.id = :hotelId
              and b.status in :statuses
              and b.checkIn < :checkOut
              and b.checkOut > :checkIn
            """)
    List<Booking> findOverlappingForHotel(@Param("hotelId") Long hotelId,
                                          @Param("checkIn") LocalDate checkIn,
                                          @Param("checkOut") LocalDate checkOut,
                                          @Param("statuses") Collection<BookingStatus> statuses);
}
