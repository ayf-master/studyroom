package edu.zjut.studyroom.reservation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@TableName("classroom_slot_occupancy")
public class ClassroomSlotOccupancy {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long classroomId;
    private LocalDate slotDate;
    private LocalTime slotStart;
    private LocalTime slotEnd;
    private String mode;
    private Integer bookedCount;
    private Integer capacity;
}
