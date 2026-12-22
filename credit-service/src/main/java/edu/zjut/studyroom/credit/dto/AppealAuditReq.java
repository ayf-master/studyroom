package edu.zjut.studyroom.credit.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AppealAuditReq {
    @NotNull
    private Boolean approved;
    private String comment;
    private Long auditorId;
}