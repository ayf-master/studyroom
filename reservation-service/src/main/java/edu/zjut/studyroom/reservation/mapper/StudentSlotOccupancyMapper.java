package edu.zjut.studyroom.reservation.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalTime;

@Mapper
public interface StudentSlotOccupancyMapper {
    @Insert("""
            INSERT INTO student_slot_occupancy (user_id, slot_date, slot_start, reservation_id)
            VALUES (#{userId}, #{slotDate}, #{slotStart}, #{reservationId})
            """)
    int insert(@Param("userId") Long userId,
               @Param("slotDate") LocalDate slotDate,
               @Param("slotStart") LocalTime slotStart,
               @Param("reservationId") Long reservationId);

    @Delete("DELETE FROM student_slot_occupancy WHERE reservation_id = #{reservationId}")
    int deleteByReservationId(@Param("reservationId") Long reservationId);
}
