-- 信誉与申诉模块演示数据
-- 导入方式：mysql -uroot -p --default-character-set=utf8mb4 < credit_seed.sql
USE credit_db;

INSERT IGNORE INTO credit_account (student_id, score, ban_until, consecutive_fulfillment) VALUES
(1, 90, NULL, 2),
(2, 100, NULL, 0),
(3, 100, NULL, 5);

INSERT IGNORE INTO violation_record (id, student_id, reservation_id, type, points, reason) VALUES
(1, 1, NULL, 'NO_SHOW', 10, '爽约，未在签到时段内完成签到');

INSERT IGNORE INTO appeal (id, violation_id, student_id, reservation_id, reason, status) VALUES
(1, 1, 1, NULL, '当天突发身体不适，已提前联系管理员说明情况，申请撤销违约扣分', 'PENDING');

INSERT IGNORE INTO teacher_stat (teacher_id, current_cancel_month, month_cancel_count, consecutive_miss_count, total_miss_count, need_audit) VALUES
(1, '2026-12', 1, 0, 0, 0);

INSERT IGNORE INTO teacher_fulfillment (id, teacher_id, reservation_id, type, reason) VALUES
(1, 1, NULL, 'FULFILL', NULL);
