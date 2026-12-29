package edu.zjut.studyroom.notify.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.zjut.studyroom.common.dto.NotifyReq;
import edu.zjut.studyroom.notify.config.NotifyProperties;
import edu.zjut.studyroom.notify.dto.NoticeVO;
import edu.zjut.studyroom.notify.dto.PageResult;
import edu.zjut.studyroom.notify.entity.SysNotice;
import edu.zjut.studyroom.notify.mapper.SysNoticeMapper;
import edu.zjut.studyroom.notify.service.NotifyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class NotifyServiceImpl implements NotifyService {

    @Autowired
    private SysNoticeMapper noticeMapper;

    @Autowired
    private NotifyProperties notifyProperties;

    @Override
    public void send(NotifyReq req) {
        boolean high = req.getPriority() != null
                && "HIGH".equalsIgnoreCase(req.getPriority().trim());

        String bizKey = req.getBizKey();
        if (bizKey != null && !bizKey.isBlank()) {
            Long exists = noticeMapper.selectCount(new LambdaQueryWrapper<SysNotice>()
                    .eq(SysNotice::getBizKey, bizKey));
            if (exists != null && exists > 0) {
                // 幂等：同一业务事件已发过，直接忽略
                return;
            }
        }

        SysNotice notice = new SysNotice();
        notice.setUserId(req.getUserId());
        notice.setType(req.getType());
        notice.setTitle(req.getTitle());
        notice.setContent(req.getContent());
        notice.setPriority(req.getPriority());
        notice.setActionUrl(req.getActionUrl());
        notice.setBizKey(bizKey);
        notice.setTopFlag(high ? 1 : 0);
        notice.setStrongRemind(high ? 1 : 0);
        notice.setIsRead(0);
        notice.setCreatedAt(LocalDateTime.now());
        if (high) {
            notice.setExpireAt(LocalDateTime.now().plusDays(notifyProperties.getStrongRemindExpireDays()));
        }
        try {
            noticeMapper.insert(notice);
        } catch (DuplicateKeyException e) {
            // 并发下唯一键 uk_biz 兜底：重复消息忽略
        }
    }

    @Override
    public PageResult<NoticeVO> pageList(Long userId, int page, int size, Integer read, Boolean top) {
        LambdaQueryWrapper<SysNotice> wrapper = new LambdaQueryWrapper<SysNotice>()
                .eq(SysNotice::getUserId, userId)
                .eq(read != null, SysNotice::getIsRead, read)
                .eq(Boolean.TRUE.equals(top), SysNotice::getTopFlag, 1)
                .orderByDesc(SysNotice::getTopFlag)
                .orderByDesc(SysNotice::getCreatedAt);

        Page<SysNotice> p = noticeMapper.selectPage(new Page<>(page, size), wrapper);
        List<NoticeVO> records = p.getRecords().stream()
                .map(this::toVO)
                .collect(Collectors.toList());
        return PageResult.of(p.getTotal(), records);
    }

    @Override
    public int unreadCount(Long userId) {
        Long count = noticeMapper.selectCount(new LambdaQueryWrapper<SysNotice>()
                .eq(SysNotice::getUserId, userId)
                .eq(SysNotice::getIsRead, 0));
        return count == null ? 0 : count.intValue();
    }

    @Override
    public int markRead(Long userId, Long id) {
        return noticeMapper.update(null, new LambdaUpdateWrapper<SysNotice>()
                .eq(SysNotice::getId, id)
                .eq(SysNotice::getUserId, userId)
                .set(SysNotice::getIsRead, 1));
    }

    @Override
    public void markAllRead(Long userId) {
        noticeMapper.update(null, new LambdaUpdateWrapper<SysNotice>()
                .eq(SysNotice::getUserId, userId)
                .eq(SysNotice::getIsRead, 0)
                .set(SysNotice::getIsRead, 1));
    }

    @Override
    public List<NoticeVO> listStrongRemind(Long userId) {
        LocalDateTime now = LocalDateTime.now();
        List<SysNotice> list = noticeMapper.selectList(new LambdaQueryWrapper<SysNotice>()
                .eq(SysNotice::getUserId, userId)
                .eq(SysNotice::getIsRead, 0)
                .eq(SysNotice::getStrongRemind, 1)
                .and(w -> w.isNull(SysNotice::getExpireAt).or().gt(SysNotice::getExpireAt, now))
                .orderByDesc(SysNotice::getCreatedAt));
        return list.stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public int cleanupExpiredNotices() {
        int days = notifyProperties.getNoticeRetentionDays();
        if (days <= 0) {
            return 0;
        }
        LocalDateTime threshold = LocalDateTime.now().minusDays(days);
        List<String> keepTypes = notifyProperties.getKeepForeverTypes();
        LambdaQueryWrapper<SysNotice> wrapper = new LambdaQueryWrapper<SysNotice>()
                .lt(SysNotice::getCreatedAt, threshold);
        if (keepTypes != null && !keepTypes.isEmpty()) {
            // 违约/取消类永不自动删除；type 为空的普通消息也允许清理
            wrapper.and(w -> w.notIn(SysNotice::getType, keepTypes).or().isNull(SysNotice::getType));
        }
        return noticeMapper.delete(wrapper);
    }

    private NoticeVO toVO(SysNotice n) {
        NoticeVO vo = new NoticeVO();
        vo.setId(n.getId());
        vo.setUserId(n.getUserId());
        vo.setType(n.getType());
        vo.setTitle(n.getTitle());
        vo.setContent(n.getContent());
        vo.setPriority(n.getPriority());
        vo.setActionUrl(n.getActionUrl());
        vo.setTopFlag(n.getTopFlag());
        vo.setStrongRemind(n.getStrongRemind());
        vo.setIsRead(n.getIsRead());
        vo.setExpireAt(n.getExpireAt());
        vo.setCreatedAt(n.getCreatedAt());
        return vo;
    }
}
