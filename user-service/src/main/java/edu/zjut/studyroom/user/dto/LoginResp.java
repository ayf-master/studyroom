package edu.zjut.studyroom.user.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginResp {
    private String token;
    private Long userId;
    private String username;
    private String role;
    private String realName;
}