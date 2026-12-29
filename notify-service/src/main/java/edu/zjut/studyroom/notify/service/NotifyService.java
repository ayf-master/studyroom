package edu.zjut.studyroom.notify.service;

import edu.zjut.studyroom.common.dto.NotifyReq;
import edu.zjut.studyroom.notify.dto.NoticeVO;
import edu.zjut.studyroom.notify.dto.PageResult;

import java.util.List;

public interface NotifyService {
    void send(NotifyReq req);

    PageResult<NoticeVO> pageList(Long userId, int page, int size, Integer read, Boolean top);

    int unreadCount(Long userId);

    /** 标记已读，返回受影响行数（0 表示消息不存在或不属于该用户） */
    int markRead(Long userId, Long id);

    void markAllRead(Long userId);

    List<NoticeVO> listStrongRemind(Long userId);

    /** 清理超过保留天数的普通消息，违约/取消类保留；返回删除条数 */
    int cleanupExpiredNotices();
}
