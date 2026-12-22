package edu.zjut.studyroom.credit.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("credit_account")
public class CreditAccount {
    @TableId(type = IdType.INPUT)
    private Long studentId;
    private Integer score;
    private LocalDateTime banUntil;
    private Integer consecutiveFulfillment;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}