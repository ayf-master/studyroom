-- notify_db 站内信消息表
CREATE TABLE IF NOT EXISTS sys_notice (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id       BIGINT       NOT NULL                COMMENT '接收用户ID',
    type          VARCHAR(64)  DEFAULT NULL            COMMENT '消息类型',
    title         VARCHAR(255) DEFAULT NULL            COMMENT '标题',
    content       TEXT                                 COMMENT '内容',
    priority      VARCHAR(16)  DEFAULT NULL            COMMENT '优先级，HIGH 表示置顶+登录强提示',
    action_url    VARCHAR(512) DEFAULT NULL            COMMENT '跳转链接，原样保存',
    biz_key       VARCHAR(255) DEFAULT NULL            COMMENT '幂等键，业务事件唯一标识，可空',
    top_flag      TINYINT      NOT NULL DEFAULT 0      COMMENT '是否置顶 0否1是',
    strong_remind TINYINT      NOT NULL DEFAULT 0      COMMENT '是否登录强提示 0否1是',
    is_read       TINYINT      NOT NULL DEFAULT 0      COMMENT '是否已读 0否1是',
    expire_at     DATETIME     DEFAULT NULL            COMMENT '过期时间，可空，只影响强提示弹窗，不影响删除',
    created_at    DATETIME     DEFAULT NULL            COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_user_id (user_id),
    KEY idx_user_read (user_id, is_read, created_at),
    UNIQUE KEY uk_biz (biz_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内信消息表';
