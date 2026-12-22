package edu.zjut.studyroom.credit.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "credit")
public class CreditProperties {
    private int initialScore = 100;
    private int noShowDeduct = 10;
    private int lateCancelDeduct = 3;
    private int locationCheatExtra = 20;
    private int banThreshold = 60;
    private int banDays = 7;
    private int restoreScoreOnBanExpire = 60;
    private int consecutiveFulfillNeed = 5;
    private int consecutiveFulfillAdd = 5;
    private int appealHours = 24;
    private int appealAuditHours = 48;
    private int appealMonthLimit = 3;
    private int teacherCancelMonthLimit = 3;
    private int teacherConsecutiveMissAudit = 3;
}