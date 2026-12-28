package edu.zjut.studyroom.reservation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@TableName("reservation")
public class Reservation {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String type;
    private Long userId;
    private Long classroomId;
    private Long seatId;
    private LocalDate reservationDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private String status;
    private LocalDateTime checkInAt;
    private Double checkInLat;
    private Double checkInLng;
    private Double checkInAccuracy;
    private LocalDateTime cancelAt;
    private String cancelReason;
    private Integer cancelPenaltyPoints;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
