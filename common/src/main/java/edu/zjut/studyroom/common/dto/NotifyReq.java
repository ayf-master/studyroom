package edu.zjut.studyroom.common.dto;

import lombok.Data;

@Data
public class NotifyReq {
    private Long userId;
    private String type;
    private String title;
    private String content;
    private String priority;
    private String actionUrl;
}