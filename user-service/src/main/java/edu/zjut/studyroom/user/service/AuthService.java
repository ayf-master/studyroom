package edu.zjut.studyroom.user.service;

import edu.zjut.studyroom.user.dto.LoginReq;
import edu.zjut.studyroom.user.dto.LoginResp;
import edu.zjut.studyroom.user.dto.RegisterReq;

public interface AuthService {
    void register(RegisterReq req);
    LoginResp login(LoginReq req);
}