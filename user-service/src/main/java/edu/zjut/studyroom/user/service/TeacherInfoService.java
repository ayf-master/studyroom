package edu.zjut.studyroom.user.service;

import edu.zjut.studyroom.user.dto.TeacherInfoReq;
import edu.zjut.studyroom.user.entity.TeacherInfo;

public interface TeacherInfoService {
    TeacherInfo saveOrUpdate(TeacherInfoReq req);
    TeacherInfo getByUserId(Long userId);
}