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

-- 模板分两类：
--   credit 场景：与 credit-service 当前发通知的场景一一对应。
--   reservation 场景：活动教室、教师改期/取消、候补等；参数名待与 reservation(A) 联调时确认。
--
-- action_url 说明：
--   时效类消息需要「消息内操作入口」，action_url 填前端路由（前端页面）。
--   占位符 {reservationId} 由调用方在 params 里传入，发送时自动替换成真实预约 ID。
--   纯通知类（教师取消、活动教室取消）没有可操作项，action_url 保持 NULL。
--   下面的路由名是约定值，需要与成员 A 的前端路由保持一致。
-- 用 INSERT IGNORE 保证重复执行不会报错。
-- 注意：老库里若已有 START_REMIND（旧名），先执行下面这行改名，再执行 INSERT IGNORE，避免残留重复模板：
--   UPDATE sys_notify_template SET code='RESERVATION_REMIND' WHERE code='START_REMIND' AND NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM sys_notify_template WHERE code='RESERVATION_REMIND') t);
INSERT IGNORE INTO sys_notify_template (code, name, type, title, content, priority, action_url, status, created_at, updated_at) VALUES
('CREDIT_BAN',        '禁约通知',           'CREDIT_BAN',      '禁约通知',         '你的信誉分已低于60分，已被禁止预约7天，到期恢复至60分。', 'HIGH',   NULL, 1, NOW(), NOW()),
('CREDIT_VIOLATION',  '违约判定',           'CREDIT_VIOLATION','违约判定',         '你有一条违约记录：{reason}，扣 {points} 分，当前 {score} 分。', 'NORMAL', NULL, 1, NOW(), NOW()),
('TEACHER_AUDIT',     '教师履约审核提醒',   'TEACHER_AUDIT',   '教师履约审核提醒', '连续未履约达到{count}次，已触发管理员审核。', 'HIGH',   NULL, 1, NOW(), NOW()),
('APPEAL_REJECT',     '申诉结果通知（驳回）', 'APPEAL_RESULT',  '申诉结果通知',     '你的申诉被驳回：{comment}', 'NORMAL', NULL, 1, NOW(), NOW()),
('APPEAL_APPROVE',    '申诉结果通知（通过）', 'APPEAL_RESULT',  '申诉结果通知',     '你的申诉已通过，扣分已撤销。', 'NORMAL', NULL, 1, NOW(), NOW()),
-- reservation 场景（参数名待与 reservation(A) 联调时确认）
('TEACHER_CANCEL',           '教师取消预约',  'TEACHER_CANCEL',           '预约取消通知',   '你的预约已被教师取消。原因：{reason}', 'HIGH',   NULL, 1, NOW(), NOW()),
('TEACHER_RESCHEDULE',       '教师改期',      'TEACHER_RESCHEDULE',       '预约改期通知',   '你的预约已改期到 {newTime}，请确认是否保留。', 'HIGH', '/reservation/reschedule/confirm/{reservationId}', 1, NOW(), NOW()),
('WAITLIST_CONFIRM',         '候补待确认',    'WAITLIST_CONFIRM',         '候补待确认',     '你候补的预约有空位了，请在 {deadline} 前确认，超时将顺延给下一位。时间：{time}', 'HIGH', '/reservation/waitlist/confirm/{reservationId}', 1, NOW(), NOW()),
('RESERVATION_REMIND',       '开始前提醒',    'RESERVATION_REMIND',       '预约即将开始',   '你的预约将于 {time} 开始，地点：{room}，请提前 15 分钟到场签到。', 'NORMAL', NULL, 1, NOW(), NOW()),
('CHECKIN_TIMEOUT_SOON',     '签到即将超时',  'CHECKIN_TIMEOUT_SOON',     '签到即将超时',   '你的预约签到将在 {deadline} 截止，超时将判定爽约并扣 {points} 分，请尽快签到。', 'HIGH', '/reservation/checkin/{reservationId}', 1, NOW(), NOW()),
('WAITLIST_FAILED',          '候补未成功',    'WAITLIST_FAILED',          '候补未成功',     '你候补的 {time} 时段已开始，未能转正，本次候补失效。', 'NORMAL', NULL, 1, NOW(), NOW()),
('ACTIVITY_CLASSROOM_CANCEL','活动教室取消',  'ACTIVITY_CLASSROOM_CANCEL','活动取消通知',   '活动「{activityName}」已被取消。原因：{reason}', 'HIGH',   NULL, 1, NOW(), NOW()),
('ACTIVITY_CLASSROOM',       '活动教室通知',  'ACTIVITY_CLASSROOM',       '活动教室通知',   '活动「{activityName}」将于 {time} 在 {room} 举行', 'NORMAL', NULL, 1, NOW(), NOW()),
('RESERVATION_NO_SHOW',      '爽约判定',      'RESERVATION_NO_SHOW',      '爽约判定通知',   '你的预约（{room}，{time}）超时未签到，已判定爽约，扣 {points} 分，当前信誉分 {score} 分。', 'NORMAL', NULL, 1, NOW(), NOW()),
('WAITLIST_TIMEOUT',         '候补超时',      'WAITLIST_TIMEOUT',         '候补名额顺延',   '你候补的 {room}（{time}）未在规定时间内确认，名额已顺延给下一位。', 'NORMAL', NULL, 1, NOW(), NOW()),
('MAKEUP_RESULT',            '补签结果',      'MAKEUP_RESULT',            '补签审核结果',   '你的补签申请审核结果为：{result}。{comment}', 'NORMAL', NULL, 1, NOW(), NOW()),
('QA_AUTO_CANCEL',           '答疑自动取消',  'QA_AUTO_CANCEL',           '答疑已取消',     '教师 {teacherName} 未在开课后 20 分钟内确认，{room}（{time}）的答疑已自动取消，不扣分。', 'HIGH', NULL, 1, NOW(), NOW());
