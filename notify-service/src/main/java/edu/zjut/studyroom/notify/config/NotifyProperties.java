package edu.zjut.studyroom.notify.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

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
}
