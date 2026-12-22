package edu.zjut.studyroom.credit.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CreditAccountResp {
    private Long studentId;
    private Integer score;
    private Boolean banned;
    private LocalDateTime banUntil;
    private Integer consecutiveFulfillment;
}