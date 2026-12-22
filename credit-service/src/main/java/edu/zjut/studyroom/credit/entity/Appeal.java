package edu.zjut.studyroom.credit.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("appeal")
public class Appeal {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long violationId;
    private Long studentId;
    private Long reservationId;
    private String reason;
    private String status;
    private String auditComment;
    private Long auditorId;
    private LocalDateTime createdAt;
    private LocalDateTime auditedAt;
}