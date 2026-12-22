package edu.zjut.studyroom.credit.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AppealReq {
    @NotNull
    private Long violationId;
    @NotNull
    private String reason;
}