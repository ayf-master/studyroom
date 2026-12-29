package edu.zjut.studyroom.reservation.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CheckInReq {
    @NotNull
    private Double latitude;
    @NotNull
    private Double longitude;
    @NotNull
    private Double accuracy;
}
