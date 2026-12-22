package edu.zjut.studyroom.user.dto;

import lombok.Data;

@Data
public class TeacherInfoReq {
    private Long userId;
    private String title;
    private String department;
    private String office;
    private String intro;
}