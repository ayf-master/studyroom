package edu.zjut.studyroom.notify.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class NoticeVO {
    private Long id;
    private Long userId;
    private String type;
    private String title;
    private String content;
    private String priority;
    private String actionUrl;
    private Integer topFlag;
    private Integer strongRemind;
    private Integer isRead;
    private LocalDateTime expireAt;
    private LocalDateTime createdAt;
}
