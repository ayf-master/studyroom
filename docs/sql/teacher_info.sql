-- 教师资料表（对应 user-service 的 TeacherInfo 实体）
-- 导入方式：mysql -uroot -p user_db < teacher_info.sql
CREATE TABLE IF NOT EXISTS teacher_info (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id BIGINT NOT NULL COMMENT '用户ID（sys_user.id）',
  title VARCHAR(64) DEFAULT NULL COMMENT '职称',
  department VARCHAR(128) DEFAULT NULL COMMENT '院系',
  office VARCHAR(128) DEFAULT NULL COMMENT '办公室',
  intro TEXT COMMENT '个人简介',
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教师资料';

-- 演示数据（userId=1 张三），可直接编辑或删除
INSERT IGNORE INTO teacher_info (user_id, title, department, office, intro) VALUES
(1, '副教授', '计算机科学与技术学院', '信息楼 A-305', '研究方向：智慧教育与智能调度；答疑安排：每周三下午');
