package edu.zjut.studyroom.user.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RegisterReq {
    @NotBlank
    private String username;
    @NotBlank
    private String password;
    @NotBlank
    private String role; // STUDENT / TEACHER
    private String realName;
    private String phone;
}