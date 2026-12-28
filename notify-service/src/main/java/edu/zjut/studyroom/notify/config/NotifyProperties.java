package edu.zjut.studyroom.notify.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 通知模块的可调参数，从 Nacos 配置中心读取，支持热更新。
 * 对应 Nacos 里的 dataId：notify-service.yaml，前缀 notify。
 */
@Data
@Component
@RefreshScope
@ConfigurationProperties(prefix = "notify")
public class NotifyProperties {
    /** 分页默认每页条数 */
    private int pageDefaultSize = 10;
    /** 分页每页最大条数，防止传入超大值 */
    private int pageMaxSize = 100;
    /** HIGH 强提示的默认有效期天数 */
    private int strongRemindExpireDays = 7;
    /** 消息保留天数，超过后每天定时清理；<=0 表示关闭自动清理 */
    private int noticeRetentionDays = 90;
    /** 永久保留的消息类型（违约、取消、禁约、教师履约审核），不参与自动清理 */
    private List<String> keepForeverTypes = new ArrayList<>(Arrays.asList(
            "CREDIT_VIOLATION",
            "CREDIT_BAN",
            "TEACHER_AUDIT",
            "TEACHER_CANCEL",
            "ACTIVITY_CLASSROOM_CANCEL"
    ));
}
