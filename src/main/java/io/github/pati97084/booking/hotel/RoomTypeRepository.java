package io.github.pati97084.booking.hotel;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoomTypeRepository extends JpaRepository<RoomType, Long> {

    List<RoomType> findByHotelIdOrderByBaseRateAsc(Long hotelId);

    List<RoomType> findByHotelIdAndActiveTrueOrderByBaseRateAsc(Long hotelId);

    boolean existsByHotelIdAndCodeIgnoreCase(Long hotelId, String code);

    /**
     * Loads a room type with a row lock so that concurrent bookings for the same
     * room type are serialised and cannot oversell the last room.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RoomType r where r.id = :id")
    Optional<RoomType> findByIdForUpdate(@Param("id") Long id);
}
