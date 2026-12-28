package edu.zjut.studyroom.notify.task;

import edu.zjut.studyroom.notify.service.NotifyService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 站内信定期清理：默认每天凌晨 3 点执行。
 * 只删超过保留天数（默认 90 天）的普通消息，违约/取消类由 NotifyProperties 白名单排除。
 */
@Component
public class NoticeCleanupTask {

    private static final Logger log = LoggerFactory.getLogger(NoticeCleanupTask.class);

    @Autowired
    private NotifyService notifyService;

    @Scheduled(cron = "${notify.cleanup-cron:0 0 3 * * *}")
    public void cleanup() {
        try {
            int deleted = notifyService.cleanupExpiredNotices();
            if (deleted > 0) {
                log.info("站内信定时清理完成，删除过期消息 {} 条", deleted);
            }
        } catch (Exception e) {
            log.error("站内信定时清理失败", e);
        }
    }
}
