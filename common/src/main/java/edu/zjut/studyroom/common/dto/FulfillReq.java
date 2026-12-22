package edu.zjut.studyroom.common.dto;

import lombok.Data;

@Data
public class FulfillReq {
    private Long studentId;
    private Long reservationId;
}