package edu.zjut.studyroom.reservation.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "reservation")
public class ReservationProperties {
    private int slotMinutes = 30;
    private int checkInBeforeMinutes = 5;
    private int checkInAfterMinutes = 15;
    private int makeupAfterMinutes = 30;
    private int freeCancelBeforeMinutes = 30;
    private int lateCancelPenalty = 3;
    private double maxLocationAccuracyMeters = 100;
}
