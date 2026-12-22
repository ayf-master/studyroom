package edu.zjut.studyroom.common.dto;

import lombok.Data;

@Data
public class DeductReq {
    private Long studentId;
    private int points;
    private String reason;
    private Long reservationId;
}