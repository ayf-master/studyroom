package edu.zjut.studyroom.notify.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 站内信消息表，对应表 sys_notice。
 */
@Data
@TableName("sys_notice")
public class SysNotice {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String type;
    private String title;
    private String content;
    private String priority;
    private String actionUrl;
    /** 幂等键：业务事件唯一标识，唯一键 uk_biz，重复插入忽略，可空 */
    private String bizKey;
    /** 是否置顶：priority=HIGH 时为 1 */
    private Integer topFlag;
    /** 是否需要登录强提示：priority=HIGH 时为 1 */
    private Integer strongRemind;
    /** 是否已读：默认 0 */
    private Integer isRead;
    /** 过期时间：可空，null 表示不过期，只影响登录强提示弹窗，不影响删除 */
    private LocalDateTime expireAt;
    private LocalDateTime createdAt;
}
