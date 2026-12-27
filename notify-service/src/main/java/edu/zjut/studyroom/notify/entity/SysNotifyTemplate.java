package edu.zjut.studyroom.notify.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 通知模板表，对应表 sys_notify_template。
 */
@Data
@TableName("sys_notify_template")
public class SysNotifyTemplate {
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 模板编号，唯一 */
    private String code;
    /** 模板名称 */
    private String name;
    /** 消息类型 */
    private String type;
    /** 标题模板，占位符 {xxx} */
    private String title;
    /** 正文模板，占位符 {xxx} */
    private String content;
    /** 优先级 HIGH/NORMAL */
    private String priority;
    /** 跳转链接模板 */
    private String actionUrl;
    /** 是否启用 1是0否 */
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
