package edu.zjut.studyroom.credit.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("teacher_fulfillment")
public class TeacherFulfillment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long teacherId;
    private Long reservationId;
    private String type;
    private String reason;
    private LocalDateTime createdAt;
}