-- 信誉与申诉模块建表脚本（对应 credit-service 实体类）
-- 导入方式：mysql -uroot -p --default-character-set=utf8mb4 < credit_schema.sql
CREATE DATABASE IF NOT EXISTS credit_db
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE credit_db;

-- 学生信誉账户（studentId 即 sys_user.id）
CREATE TABLE IF NOT EXISTS credit_account (
  student_id BIGINT NOT NULL COMMENT '学生用户ID',
  score INT NOT NULL DEFAULT 100 COMMENT '当前信誉分',
  ban_until DATETIME DEFAULT NULL COMMENT '禁约截止时间，NULL 表示未禁约',
  consecutive_fulfillment INT NOT NULL DEFAULT 0 COMMENT '连续履约次数',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生信誉账户';

-- 违约记录
CREATE TABLE IF NOT EXISTS violation_record (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  student_id BIGINT NOT NULL COMMENT '学生用户ID',
  reservation_id BIGINT DEFAULT NULL COMMENT '关联预约ID',
  type VARCHAR(32) DEFAULT NULL COMMENT '违约类型：NO_SHOW / LATE_CANCEL / LOCATION_CHEAT',
  points INT DEFAULT NULL COMMENT '扣分',
  reason VARCHAR(255) DEFAULT NULL COMMENT '违约原因',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_student_id (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='违约记录';

-- 申诉记录
CREATE TABLE IF NOT EXISTS appeal (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  violation_id BIGINT DEFAULT NULL COMMENT '关联违约记录ID',
  student_id BIGINT NOT NULL COMMENT '申诉学生ID',
  reservation_id BIGINT DEFAULT NULL COMMENT '关联预约ID',
  reason TEXT COMMENT '申诉理由',
  status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING / APPROVED / REJECTED / AUTO_APPROVED',
  audit_comment VARCHAR(255) DEFAULT NULL COMMENT '审核意见',
  auditor_id BIGINT DEFAULT NULL COMMENT '审核人ID',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  audited_at DATETIME DEFAULT NULL COMMENT '审核时间',
  PRIMARY KEY (id),
  KEY idx_student_id (student_id),
  KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='信誉分申诉';

-- 教师履约记录
CREATE TABLE IF NOT EXISTS teacher_fulfillment (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  teacher_id BIGINT NOT NULL COMMENT '教师用户ID',
  reservation_id BIGINT DEFAULT NULL COMMENT '关联预约ID',
  type VARCHAR(32) DEFAULT NULL COMMENT 'MISS / CANCEL / FULFILL',
  reason VARCHAR(255) DEFAULT NULL COMMENT '原因',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_teacher_id (teacher_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教师履约记录';

-- 教师统计（用于教师取消/爽约次数限制与履约审核）
CREATE TABLE IF NOT EXISTS teacher_stat (
  teacher_id BIGINT NOT NULL COMMENT '教师用户ID',
  current_cancel_month VARCHAR(7) DEFAULT NULL COMMENT '当前统计月份，如 2026-12',
  month_cancel_count INT NOT NULL DEFAULT 0 COMMENT '本月取消次数',
  consecutive_miss_count INT NOT NULL DEFAULT 0 COMMENT '连续爽约次数',
  total_miss_count INT NOT NULL DEFAULT 0 COMMENT '累计爽约次数',
  need_audit INT NOT NULL DEFAULT 0 COMMENT '是否需要履约审核：0 否 1 是',
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (teacher_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教师履约统计';
