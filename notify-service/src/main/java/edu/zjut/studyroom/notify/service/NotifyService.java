package edu.zjut.studyroom.notify.service;

import edu.zjut.studyroom.common.dto.NotifyReq;
import edu.zjut.studyroom.notify.dto.NoticeVO;
import edu.zjut.studyroom.notify.dto.PageResult;

import java.util.List;

public interface NotifyService {
    void send(NotifyReq req);

    PageResult<NoticeVO> pageList(Long userId, int page, int size, Integer read, Boolean top);

    int unreadCount(Long userId);

    void markRead(Long userId, Long id);

    void markAllRead(Long userId);

    List<NoticeVO> listStrongRemind(Long userId);
}
