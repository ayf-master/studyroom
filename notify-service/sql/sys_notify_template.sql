-- notify_db 通知模板表
CREATE TABLE IF NOT EXISTS sys_notify_template (
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    code       VARCHAR(64)  NOT NULL                COMMENT '模板编号，唯一',
    name       VARCHAR(64)  DEFAULT NULL            COMMENT '模板名称',
    type       VARCHAR(64)  DEFAULT NULL            COMMENT '消息类型',
    title      VARCHAR(255) DEFAULT NULL            COMMENT '标题模板，占位符 {xxx}',
    content    TEXT                                 COMMENT '正文模板，占位符 {xxx}',
    priority   VARCHAR(16)  DEFAULT NULL            COMMENT '优先级 HIGH/NORMAL',
    action_url VARCHAR(512) DEFAULT NULL            COMMENT '跳转链接模板',
    status     TINYINT      NOT NULL DEFAULT 1      COMMENT '是否启用 1是0否',
    created_at DATETIME     DEFAULT NULL            COMMENT '创建时间',
    updated_at DATETIME     DEFAULT NULL            COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知模板表';

-- 示例模板：与 credit-service 当前发通知的场景一一对应，可自行增改。
-- 用 INSERT IGNORE 保证重复执行不会报错。
INSERT IGNORE INTO sys_notify_template (code, name, type, title, content, priority, action_url, status, created_at, updated_at) VALUES
('CREDIT_BAN',        '禁约通知',           'CREDIT_BAN',      '禁约通知',         '你的信誉分已低于60分，已被禁止预约7天，到期恢复至60分。', 'HIGH',   NULL, 1, NOW(), NOW()),
('CREDIT_VIOLATION',  '违约判定',           'CREDIT_VIOLATION','违约判定',         '你有一条违约记录：{reason}，扣 {points} 分，当前 {score} 分。', 'NORMAL', NULL, 1, NOW(), NOW()),
('TEACHER_AUDIT',     '教师履约审核提醒',   'TEACHER_AUDIT',   '教师履约审核提醒', '连续未履约达到{count}次，已触发管理员审核。', 'HIGH',   NULL, 1, NOW(), NOW()),
('APPEAL_REJECT',     '申诉结果通知（驳回）', 'APPEAL_RESULT',  '申诉结果通知',     '你的申诉被驳回：{comment}', 'NORMAL', NULL, 1, NOW(), NOW()),
('APPEAL_APPROVE',    '申诉结果通知（通过）', 'APPEAL_RESULT',  '申诉结果通知',     '你的申诉已通过，扣分已撤销。', 'NORMAL', NULL, 1, NOW(), NOW());
