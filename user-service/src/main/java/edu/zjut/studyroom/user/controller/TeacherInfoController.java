package edu.zjut.studyroom.user.controller;

import edu.zjut.studyroom.common.result.Result;
import edu.zjut.studyroom.user.dto.TeacherInfoReq;
import edu.zjut.studyroom.user.entity.TeacherInfo;
import edu.zjut.studyroom.user.service.TeacherInfoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user/teacher")
public class TeacherInfoController {

    @Autowired
    private TeacherInfoService teacherInfoService;

    @PostMapping("/info")
    public Result<TeacherInfo> saveOrUpdate(@RequestBody TeacherInfoReq req) {
        return Result.ok(teacherInfoService.saveOrUpdate(req));
    }

    @GetMapping("/info/{userId}")
    public Result<TeacherInfo> get(@PathVariable Long userId) {
        return Result.ok(teacherInfoService.getByUserId(userId));
    }
}