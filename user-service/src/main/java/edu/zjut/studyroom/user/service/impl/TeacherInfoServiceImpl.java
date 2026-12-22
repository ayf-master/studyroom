package edu.zjut.studyroom.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import edu.zjut.studyroom.user.dto.TeacherInfoReq;
import edu.zjut.studyroom.user.entity.TeacherInfo;
import edu.zjut.studyroom.user.mapper.TeacherInfoMapper;
import edu.zjut.studyroom.user.service.TeacherInfoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class TeacherInfoServiceImpl implements TeacherInfoService {

    @Autowired
    private TeacherInfoMapper teacherInfoMapper;

    @Override
    public TeacherInfo saveOrUpdate(TeacherInfoReq req) {
        TeacherInfo old = teacherInfoMapper.selectOne(new LambdaQueryWrapper<TeacherInfo>()
                .eq(TeacherInfo::getUserId, req.getUserId()));
        if (old == null) {
            old = new TeacherInfo();
            old.setUserId(req.getUserId());
        }
        old.setTitle(req.getTitle());
        old.setDepartment(req.getDepartment());
        old.setOffice(req.getOffice());
        old.setIntro(req.getIntro());
        if (old.getId() == null) {
            teacherInfoMapper.insert(old);
        } else {
            teacherInfoMapper.updateById(old);
        }
        return old;
    }

    @Override
    public TeacherInfo getByUserId(Long userId) {
        return teacherInfoMapper.selectOne(new LambdaQueryWrapper<TeacherInfo>()
                .eq(TeacherInfo::getUserId, userId));
    }
}