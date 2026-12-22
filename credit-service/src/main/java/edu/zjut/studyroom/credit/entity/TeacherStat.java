package edu.zjut.studyroom.credit.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("teacher_stat")
public class TeacherStat {
    @TableId(type = IdType.INPUT)
    private Long teacherId;
    private String currentCancelMonth;
    private Integer monthCancelCount;
    private Integer consecutiveMissCount;
    private Integer totalMissCount;
    private Integer needAudit;
    private LocalDateTime updatedAt;
}