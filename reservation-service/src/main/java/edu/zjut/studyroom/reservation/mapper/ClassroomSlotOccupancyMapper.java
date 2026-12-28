package edu.zjut.studyroom.reservation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.zjut.studyroom.reservation.entity.ClassroomSlotOccupancy;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;
import java.time.LocalTime;

@Mapper
public interface ClassroomSlotOccupancyMapper extends BaseMapper<ClassroomSlotOccupancy> {
    @Insert("""
            INSERT IGNORE INTO classroom_slot_occupancy
                (classroom_id, slot_date, slot_start, slot_end, mode, booked_count, capacity)
            VALUES
                (#{classroomId}, #{slotDate}, #{slotStart}, #{slotEnd}, 'OPEN', 0, #{capacity})
            """)
    int insertOpenSlotIfAbsent(@Param("classroomId") Long classroomId,
                               @Param("slotDate") LocalDate slotDate,
                               @Param("slotStart") LocalTime slotStart,
                               @Param("slotEnd") LocalTime slotEnd,
                               @Param("capacity") int capacity);

    @Select("""
            SELECT * FROM classroom_slot_occupancy
            WHERE classroom_id = #{classroomId}
              AND slot_date = #{slotDate}
              AND slot_start = #{slotStart}
            FOR UPDATE
            """)
    ClassroomSlotOccupancy lockSlot(@Param("classroomId") Long classroomId,
                                    @Param("slotDate") LocalDate slotDate,
                                    @Param("slotStart") LocalTime slotStart);

    @Update("""
            UPDATE classroom_slot_occupancy
            SET mode = #{mode}, booked_count = #{bookedCount}
            WHERE id = #{id}
            """)
    int updateAllocation(@Param("id") Long id,
                         @Param("mode") String mode,
                         @Param("bookedCount") int bookedCount);
}
