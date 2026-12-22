package edu.zjut.studyroom.common.dto;

import lombok.Data;

@Data
public class TeacherFulfillReq {
    private Long teacherId;
    private Long reservationId;
}