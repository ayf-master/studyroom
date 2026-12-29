package edu.zjut.studyroom.reservation.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalTime;

@Mapper
public interface SeatSlotOccupancyMapper {
    @Insert("""
            INSERT INTO seat_slot_occupancy (seat_id, slot_date, slot_start, reservation_id)
            VALUES (#{seatId}, #{slotDate}, #{slotStart}, #{reservationId})
            """)
    int insert(@Param("seatId") Long seatId,
               @Param("slotDate") LocalDate slotDate,
               @Param("slotStart") LocalTime slotStart,
               @Param("reservationId") Long reservationId);

    @Delete("DELETE FROM seat_slot_occupancy WHERE reservation_id = #{reservationId}")
    int deleteByReservationId(@Param("reservationId") Long reservationId);
}
