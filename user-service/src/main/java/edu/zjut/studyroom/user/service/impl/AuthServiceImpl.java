package edu.zjut.studyroom.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import edu.zjut.studyroom.common.exception.BusinessException;
import edu.zjut.studyroom.common.jwt.JwtUtil;
import edu.zjut.studyroom.common.result.ErrorCode;
import edu.zjut.studyroom.user.config.JwtProperties;
import edu.zjut.studyroom.user.dto.LoginReq;
import edu.zjut.studyroom.user.dto.LoginResp;
import edu.zjut.studyroom.user.dto.RegisterReq;
import edu.zjut.studyroom.user.entity.SysUser;
import edu.zjut.studyroom.user.mapper.SysUserMapper;
import edu.zjut.studyroom.user.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtProperties jwtProperties;

    @Override
    public void register(RegisterReq req) {
        String role = req.getRole().toUpperCase();
        if (!"STUDENT".equals(role) && !"TEACHER".equals(role)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "只允许注册 STUDENT 或 TEACHER");
        }

        Long count = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, req.getUsername()));
        if (count > 0) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "用户名已存在");
        }

        SysUser user = new SysUser();
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setRole(role);
        user.setRealName(req.getRealName());
        user.setPhone(req.getPhone());
        user.setStatus(1);
        userMapper.insert(user);
    }

    @Override
    public LoginResp login(LoginReq req) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, req.getUsername()));
        if (user == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED.getCode(), "用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ErrorCode.FORBIDDEN.getCode(), "账号已禁用");
        }
        if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED.getCode(), "用户名或密码错误");
        }

        JwtUtil jwtUtil = new JwtUtil(jwtProperties.getSecret(), jwtProperties.getExpireSeconds());
        String token = jwtUtil.generate(user.getId(), user.getRole());
        return new LoginResp(token, user.getId(), user.getUsername(), user.getRole(), user.getRealName());
    }
}