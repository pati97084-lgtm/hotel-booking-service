package io.github.pati97084.booking.hotel;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SeasonalRateRepository extends JpaRepository<SeasonalRate, Long> {

    List<SeasonalRate> findByRoomTypeIdOrderByStartDateAsc(Long roomTypeId);

    /** Seasonal rates of a room type that cover at least one day in {@code [from, to]}. */
    @Query("""
            select s from SeasonalRate s
            where s.roomType.id = :roomTypeId
              and s.startDate <= :to
              and s.endDate >= :from
            order by s.startDate
            """)
    List<SeasonalRate> findOverlapping(@Param("roomTypeId") Long roomTypeId,
                                       @Param("from") LocalDate from,
                                       @Param("to") LocalDate to);
}
