package edu.zjut.studyroom.user.controller;

import edu.zjut.studyroom.common.result.Result;
import edu.zjut.studyroom.user.dto.LoginReq;
import edu.zjut.studyroom.user.dto.LoginResp;
import edu.zjut.studyroom.user.dto.RegisterReq;
import edu.zjut.studyroom.user.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterReq req) {
        authService.register(req);
        return Result.ok();
    }

    @PostMapping("/login")
    public Result<LoginResp> login(@Valid @RequestBody LoginReq req) {
        return Result.ok(authService.login(req));
    }
}