-- =============================================================================
-- 山东政法学院 - 大学生劳动教育修养评价与实践管理平台
-- 第一阶段（M1：架构底座与班级级权限系统）初始化 DDL 与种子数据
-- 数据库版本：MySQL 8.0+ | 字符集：utf8mb4 / utf8mb4_general_ci
-- =============================================================================

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS `sdupsl_labor`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;

USE `sdupsl_labor`;

-- -----------------------------------------------------------------------------
-- 1. sys_department（二级学院表）
-- -----------------------------------------------------------------------------
DROP TABLE IF EXISTS `rel_teacher_class`;
DROP TABLE IF EXISTS `sys_user`;
DROP TABLE IF EXISTS `sys_class`;
DROP TABLE IF EXISTS `sys_semester`;
DROP TABLE IF EXISTS `sys_department`;

CREATE TABLE `sys_department` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `dept_code` VARCHAR(32) NOT NULL COMMENT '学院编码',
  `dept_name` VARCHAR(64) NOT NULL COMMENT '学院名称（如法学院、民商法学院）',
  `crawl_list_url` VARCHAR(512) DEFAULT NULL COMMENT '学院官网通知栏URL（为阶段二爬虫预留）',
  `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序权重（升序）',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dept_code` (`dept_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='二级学院表';

-- -----------------------------------------------------------------------------
-- 2. sys_semester（学年学期配置表）
-- -----------------------------------------------------------------------------
CREATE TABLE `sys_semester` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `semester_code` VARCHAR(16) NOT NULL COMMENT '学期编码，如 2026-2027-1',
  `semester_name` VARCHAR(64) NOT NULL COMMENT '学期名称，如 2026-2027学年第一学期',
  `academic_year` VARCHAR(9) NOT NULL COMMENT '学年，如 2026-2027',
  `is_current` TINYINT NOT NULL DEFAULT 0 COMMENT '是否当前激活学期：1-是, 0-否（全表同时仅允许1条为1）',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_semester_code` (`semester_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学年学期配置表';

-- -----------------------------------------------------------------------------
-- 3. sys_class（行政班级与7年归档周期表）
-- -----------------------------------------------------------------------------
CREATE TABLE `sys_class` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `dept_id` BIGINT NOT NULL COMMENT '所属学院ID',
  `major_name` VARCHAR(64) NOT NULL COMMENT '专业名称',
  `class_name` VARCHAR(64) NOT NULL COMMENT '班级全称，如 2024级法学1班',
  `enroll_year` SMALLINT NOT NULL COMMENT '入学年份，如 2024',
  `graduation_date` DATE NOT NULL COMMENT '预计毕业日期，如 2028-07-01',
  `archive_expire_date` DATE NOT NULL COMMENT '档案保留截止日 = graduation_date + 3年（毕业三年后）',
  `lifecycle_status` TINYINT NOT NULL DEFAULT 1 COMMENT '生命周期状态：1-在校活跃期, 2-毕业封存只读期(毕业0~3年), 3-到期已清理',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_class_name` (`class_name`),
  KEY `idx_dept_enroll` (`dept_id`, `enroll_year`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='行政班级与7年归档周期表';

-- -----------------------------------------------------------------------------
-- 4. sys_user（统一用户表）
-- -----------------------------------------------------------------------------
CREATE TABLE `sys_user` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `username` VARCHAR(32) NOT NULL COMMENT '登录账号：学号或教师工号或管理员账号',
  `password_hash` VARCHAR(128) NOT NULL COMMENT 'BCrypt加密密码',
  `real_name` VARCHAR(32) NOT NULL COMMENT '真实姓名',
  `role_type` VARCHAR(16) NOT NULL COMMENT '角色枚举：ADMIN / TEACHER / STUDENT',
  `dept_id` BIGINT DEFAULT NULL COMMENT '所属学院ID',
  `class_id` BIGINT DEFAULT NULL COMMENT '行政班级ID（STUDENT角色必填）',
  `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号码',
  `avatar_url` VARCHAR(512) DEFAULT NULL COMMENT '头像URL',
  `must_change_pwd` TINYINT NOT NULL DEFAULT 1 COMMENT '首次登录提醒改密标识：1-需改密, 0-已改密',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '账号状态：1-启用, 0-禁用',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_role_class` (`role_type`, `class_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='统一用户表';

-- -----------------------------------------------------------------------------
-- 5. rel_teacher_class（教师—多班级授课权限绑定表）
-- -----------------------------------------------------------------------------
CREATE TABLE `rel_teacher_class` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `teacher_id` BIGINT NOT NULL COMMENT '教师 user.id',
  `class_id` BIGINT NOT NULL COMMENT '班级 class.id',
  `semester_code` VARCHAR(16) NOT NULL COMMENT '学期编码，如 2026-2027-1',
  `is_active` TINYINT NOT NULL DEFAULT 1 COMMENT '是否生效：1-生效, 0-失效',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_teacher_class_sem` (`teacher_id`, `class_id`, `semester_code`),
  KEY `idx_class_sem` (`class_id`, `semester_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='教师—多班级授课权限绑定表';

-- =============================================================================
-- 6. 预置开箱即用种子数据
-- =============================================================================

-- 6.1 二级学院（法学院、民商法学院）
INSERT INTO `sys_department` (`id`, `dept_code`, `dept_name`, `crawl_list_url`, `sort_order`) VALUES
  (1, 'LAW', '法学院', 'https://fxy.sdupsl.edu.cn/tzgg.htm', 1),
  (2, 'CIVIL_LAW', '民商法学院', 'https://msfxy.sdupsl.edu.cn/tzgg.htm', 2);

-- 6.2 学年学期配置（当前激活学期：2026-2027-1，附带1条历史学期供学期切换联调）
INSERT INTO `sys_semester` (`id`, `semester_code`, `semester_name`, `academic_year`, `is_current`) VALUES
  (1, '2025-2026-2', '2025-2026学年第二学期', '2025-2026', 0),
  (2, '2026-2027-1', '2026-2027学年第一学期', '2026-2027', 1);

-- 6.3 行政班级（3个班级，毕业日 2028-07-01，档案到期日 2031-07-01）
INSERT INTO `sys_class` (`id`, `dept_id`, `major_name`, `class_name`, `enroll_year`, `graduation_date`, `archive_expire_date`, `lifecycle_status`) VALUES
  (1, 1, '法学', '2024级法学1班', 2024, '2028-07-01', '2031-07-01', 1),
  (2, 1, '法学', '2024级法学2班', 2024, '2028-07-01', '2031-07-01', 1),
  (3, 2, '民商法学', '2024级民商法1班', 2024, '2028-07-01', '2031-07-01', 1);

-- 6.4 统一用户：
-- 管理员 admin / Admin@123456
-- 教师 T2026001（张老师） / Teacher@123
-- 教师 T2026002（李老师） / Teacher@123
-- 6名学生（每班2人） / Student@123
INSERT INTO `sys_user` (`id`, `username`, `password_hash`, `real_name`, `role_type`, `dept_id`, `class_id`, `phone`, `avatar_url`, `must_change_pwd`, `status`) VALUES
  (1, 'admin', '$2a$10$FDPexMpoHFBArNOSSv5F6./HHVeSk1TO5VuN6d7WbsD.LfsEqdNLC', '系统超级管理员', 'ADMIN', NULL, NULL, '13800000001', NULL, 0, 1),
  (2, 'T2026001', '$2a$10$TOWxrQTDpFzIr.Bt14oK/Orb06TUnShGPSjPVHLly5zIVxSK6Qpuu', '张老师', 'TEACHER', 1, NULL, '13805310001', NULL, 1, 1),
  (3, 'T2026002', '$2a$10$TOWxrQTDpFzIr.Bt14oK/Orb06TUnShGPSjPVHLly5zIVxSK6Qpuu', '李老师', 'TEACHER', 2, NULL, '13805310002', NULL, 1, 1),
  (4, '2024010101', '$2a$10$Bf.ZzNBcuJj3Z00wrwfsaO6ER5h7rPO8S3Svq84H9I2GUHZ9Kmhiu', '王明远', 'STUDENT', 1, 1, '15605310101', NULL, 1, 1),
  (5, '2024010102', '$2a$10$Bf.ZzNBcuJj3Z00wrwfsaO6ER5h7rPO8S3Svq84H9I2GUHZ9Kmhiu', '林知夏', 'STUDENT', 1, 1, '15605310102', NULL, 1, 1),
  (6, '2024010201', '$2a$10$Bf.ZzNBcuJj3Z00wrwfsaO6ER5h7rPO8S3Svq84H9I2GUHZ9Kmhiu', '陈思源', 'STUDENT', 1, 2, '15605310201', NULL, 1, 1),
  (7, '2024010202', '$2a$10$Bf.ZzNBcuJj3Z00wrwfsaO6ER5h7rPO8S3Svq84H9I2GUHZ9Kmhiu', '赵清荷', 'STUDENT', 1, 2, '15605310202', NULL, 1, 1),
  (8, '2024020101', '$2a$10$Bf.ZzNBcuJj3Z00wrwfsaO6ER5h7rPO8S3Svq84H9I2GUHZ9Kmhiu', '周怀瑾', 'STUDENT', 2, 3, '15605310301', NULL, 1, 1),
  (9, '2024020102', '$2a$10$Bf.ZzNBcuJj3Z00wrwfsaO6ER5h7rPO8S3Svq84H9I2GUHZ9Kmhiu', '苏婉宁', 'STUDENT', 2, 3, '15605310302', NULL, 1, 1);

-- 6.5 教师-班级授课权限绑定：
-- 张老师（id=2, T2026001）绑定 2024级法学1班（id=1）和 2024级法学2班（id=2）
-- 李老师（id=3, T2026002）仅绑定 2024级民商法1班（id=3）
INSERT INTO `rel_teacher_class` (`id`, `teacher_id`, `class_id`, `semester_code`, `is_active`) VALUES
  (1, 2, 1, '2026-2027-1', 1),
  (2, 2, 2, '2026-2027-1', 1),
  (3, 3, 3, '2026-2027-1', 1);
