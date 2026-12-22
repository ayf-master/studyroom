package edu.zjut.studyroom.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("teacher_info")
public class TeacherInfo {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String title;
    private String department;
    private String office;
    private String intro;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}