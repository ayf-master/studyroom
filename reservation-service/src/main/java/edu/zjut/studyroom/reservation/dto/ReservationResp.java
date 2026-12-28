package edu.zjut.studyroom.reservation.dto;

import edu.zjut.studyroom.reservation.entity.Reservation;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@Builder
public class ReservationResp {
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
    private LocalDateTime cancelAt;
    private Integer cancelPenaltyPoints;

    public static ReservationResp from(Reservation reservation) {
        return ReservationResp.builder()
                .id(reservation.getId())
                .type(reservation.getType())
                .userId(reservation.getUserId())
                .classroomId(reservation.getClassroomId())
                .seatId(reservation.getSeatId())
                .reservationDate(reservation.getReservationDate())
                .startTime(reservation.getStartTime())
                .endTime(reservation.getEndTime())
                .status(reservation.getStatus())
                .checkInAt(reservation.getCheckInAt())
                .cancelAt(reservation.getCancelAt())
                .cancelPenaltyPoints(reservation.getCancelPenaltyPoints())
                .build();
    }
}
