package edu.zjut.studyroom.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import edu.zjut.studyroom.common.dto.UserDTO;
import edu.zjut.studyroom.common.result.Result;
import edu.zjut.studyroom.user.entity.SysUser;
import edu.zjut.studyroom.user.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/internal/user")
public class UserInternalController {

    @Autowired
    private SysUserMapper userMapper;

    @GetMapping("/{id}")
    public Result<UserDTO> getUser(@PathVariable("id") Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            return Result.ok(null);
        }
        UserDTO dto = new UserDTO();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setRole(user.getRole());
        dto.setRealName(user.getRealName());
        return Result.ok(dto);
    }

    @PostMapping("/batch")
    public Result<List<UserDTO>> batchGet(@RequestBody List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Result.ok(new ArrayList<>());
        }
        List<SysUser> users = userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .in(SysUser::getId, ids));
        List<UserDTO> list = users.stream().map(user -> {
            UserDTO dto = new UserDTO();
            dto.setId(user.getId());
            dto.setUsername(user.getUsername());
            dto.setRole(user.getRole());
            dto.setRealName(user.getRealName());
            return dto;
        }).collect(Collectors.toList());
        return Result.ok(list);
    }
}