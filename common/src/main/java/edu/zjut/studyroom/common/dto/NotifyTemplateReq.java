package edu.zjut.studyroom.common.dto;

import lombok.Data;

import java.util.Map;

/**
 * 按模板发通知的请求，供其他服务通过 Feign 调用。
 */
@Data
public class NotifyTemplateReq {
    /** 接收用户 ID */
    private Long userId;
    /** 模板编号，对应 sys_notify_template.code */
    private String templateCode;
    /** 模板参数，用于替换标题/正文里的 {占位符} */
    private Map<String, String> params;
    /** 可选：直接覆盖模板里配置的跳转链接 */
    private String actionUrl;
    /** 幂等键：业务事件唯一标识，重复发送时直接忽略，可空 */
    private String bizKey;
}
