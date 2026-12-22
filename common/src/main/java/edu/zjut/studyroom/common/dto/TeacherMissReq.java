package edu.zjut.studyroom.common.dto;

import lombok.Data;

@Data
public class TeacherMissReq {
    private Long teacherId;
    private Long reservationId;
    private String reason;
}