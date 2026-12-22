package edu.zjut.studyroom.common.dto;

import lombok.Data;

@Data
public class TeacherCancelReq {
    private Long teacherId;
    private Long reservationId;
    private String reason;
    private Boolean adminApproved;
}