-- =============================================================================
-- 山东政法学院 - 大学生劳动教育修养评价与实践管理平台
-- 第二阶段（M2：双模式实践活动中心与平时图文实践记录库）增量 DDL 与种子数据
-- 数据库版本：MySQL 8.0+ | 字符集：utf8mb4 / utf8mb4_general_ci
-- =============================================================================

SET NAMES utf8mb4;
USE `sdupsl_labor`;

DROP TABLE IF EXISTS `prac_daily_log`;
DROP TABLE IF EXISTS `act_internal_signup`;
DROP TABLE IF EXISTS `act_internal_event`;
DROP TABLE IF EXISTS `act_crawl_activity`;
DROP TABLE IF EXISTS `act_crawl_source`;

-- -----------------------------------------------------------------------------
-- 1. act_crawl_source（学校官网爬虫源与选择器配置表）
-- -----------------------------------------------------------------------------
CREATE TABLE `act_crawl_source` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `dept_id` BIGINT DEFAULT NULL COMMENT '关联二级学院ID（校级主站/校团委可为NULL）',
  `source_name` VARCHAR(64) NOT NULL COMMENT '数据源名称，如 山东政法学院-通知公告、青年山政-社会实践、法学院-通知公告',
  `base_url` VARCHAR(255) NOT NULL COMMENT '站点根域名，用于相对路径转绝对URL',
  `list_url` VARCHAR(512) NOT NULL COMMENT '通知列表页URL',
  `item_selector` VARCHAR(128) NOT NULL COMMENT '列表条目CSS选择器',
  `title_selector` VARCHAR(128) NOT NULL COMMENT '标题超链接CSS选择器',
  `date_selector` VARCHAR(128) DEFAULT NULL COMMENT '发布日期CSS选择器',
  `content_selector` VARCHAR(128) DEFAULT NULL COMMENT '详情页正文容器CSS选择器',
  `keyword_whitelist` VARCHAR(512) DEFAULT NULL COMMENT '关键词白名单（逗号分隔，为空则使用系统默认关键词库）',
  `default_audit_status` TINYINT NOT NULL DEFAULT 1 COMMENT '采集后默认状态：1-直接公开, 0-待审核',
  `consecutive_empty_count` INT NOT NULL DEFAULT 0 COMMENT '连续空列表/失败次数（>=3 前端高亮改版预警）',
  `last_crawl_at` DATETIME DEFAULT NULL COMMENT '最近采集时间',
  `last_crawl_msg` VARCHAR(255) DEFAULT NULL COMMENT '最近采集状态说明',
  `is_enabled` TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用：1-启用, 0-停用',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学校官网爬虫源与选择器配置表';

-- -----------------------------------------------------------------------------
-- 2. act_crawl_activity（学校官网公开实践活动表）
-- -----------------------------------------------------------------------------
CREATE TABLE `act_crawl_activity` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `source_id` BIGINT DEFAULT NULL COMMENT '关联爬虫源ID（手动补录为NULL）',
  `title` VARCHAR(255) NOT NULL COMMENT '活动通知标题',
  `source_dept` VARCHAR(64) NOT NULL COMMENT '发布部门/学院名称',
  `origin_url` VARCHAR(512) NOT NULL COMMENT '学校官网原网页超链接',
  `url_hash` CHAR(32) NOT NULL COMMENT 'origin_url 的32位MD5防重指纹',
  `apply_url` VARCHAR(512) DEFAULT NULL COMMENT '提取出的报名链接或报名附件下载链接',
  `publish_date` DATE DEFAULT NULL COMMENT '原通知发布日期',
  `summary` VARCHAR(500) DEFAULT NULL COMMENT '正文纯文本摘要',
  `is_pinned` TINYINT NOT NULL DEFAULT 0 COMMENT '是否置顶：1-置顶, 0-普通',
  `audit_status` TINYINT NOT NULL DEFAULT 1 COMMENT '0-待审, 1-公开展示, 2-已隐藏',
  `crawled_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '采集时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_url_hash` (`url_hash`),
  KEY `idx_status_pin_date` (`audit_status`, `is_pinned`, `publish_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学校官网公开实践活动表';

-- -----------------------------------------------------------------------------
-- 3. act_internal_event（校内/教师群手动发布实践活动表）
-- -----------------------------------------------------------------------------
CREATE TABLE `act_internal_event` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `publisher_id` BIGINT NOT NULL COMMENT '发布管理员 user.id',
  `semester_code` VARCHAR(16) NOT NULL COMMENT '所属学期编码，如 2026-2027-1',
  `title` VARCHAR(200) NOT NULL COMMENT '活动标题',
  `cover_image_url` VARCHAR(512) DEFAULT NULL COMMENT '活动宣传封面图（可选，复用MinIO）',
  `labor_type` VARCHAR(16) NOT NULL COMMENT '劳动分类：DAILY(日常劳动) / SERVICE(服务劳动) / PRO(专业劳动)',
  `description` TEXT NOT NULL COMMENT '活动详情与要求说明',
  `location` VARCHAR(128) NOT NULL COMMENT '活动集合/开展地点',
  `event_start_time` DATETIME NOT NULL COMMENT '活动开始时间',
  `event_end_time` DATETIME NOT NULL COMMENT '活动结束时间',
  `signup_deadline` DATETIME NOT NULL COMMENT '报名截止时间',
  `max_quota` INT NOT NULL DEFAULT 0 COMMENT '人数上限（0表示不限名额）',
  `current_count` INT NOT NULL DEFAULT 0 COMMENT '当前有效报名人数',
  `scope_class_ids` JSON DEFAULT NULL COMMENT '限定可见与可报名的班级ID数组（NULL或[]表示全校开放）',
  `ext_form_schema` JSON DEFAULT NULL COMMENT '动态扩展报名字段定义JSON数组',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1-已发布, 0-草稿, 2-已关闭下架',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_sem_status_type` (`semester_code`, `status`, `labor_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='校内/教师群手动发布实践活动表';

-- -----------------------------------------------------------------------------
-- 4. act_internal_signup（内部实践活动学生报名记录表）
-- -----------------------------------------------------------------------------
CREATE TABLE `act_internal_signup` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `event_id` BIGINT NOT NULL COMMENT '关联活动ID',
  `student_id` BIGINT NOT NULL COMMENT '报名学生 user.id',
  `class_id` BIGINT NOT NULL COMMENT '冗余学生所属班级ID',
  `contact_phone` VARCHAR(20) NOT NULL COMMENT '报名联系电话',
  `ext_form_data` JSON DEFAULT NULL COMMENT '动态扩展文本/下拉字段填写结果键值JSON',
  `attachment_urls` JSON DEFAULT NULL COMMENT '学生上传的报名附件数组',
  `signup_status` TINYINT NOT NULL DEFAULT 1 COMMENT '1-已报名(有效), 2-学生已取消, 3-管理员已驳回',
  `reject_reason` VARCHAR(255) DEFAULT NULL COMMENT '驳回原因',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_event_student` (`event_id`, `student_id`),
  KEY `idx_event_status` (`event_id`, `signup_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='内部实践活动学生报名记录表';

-- -----------------------------------------------------------------------------
-- 5. prac_daily_log（学生平时图文实践动态记录库 — 纯图文无视频）
-- -----------------------------------------------------------------------------
CREATE TABLE `prac_daily_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `student_id` BIGINT NOT NULL COMMENT '学生 user.id',
  `class_id` BIGINT NOT NULL COMMENT '冗余班级ID，直接对接 @TeacherClassScope 权限过滤',
  `academic_year` VARCHAR(9) NOT NULL COMMENT '所属学年，如 2026-2027',
  `semester_code` VARCHAR(16) NOT NULL COMMENT '所属学期编码，如 2026-2027-1',
  `linked_event_id` BIGINT DEFAULT NULL COMMENT '可选关联的校内实践活动 act_internal_event.id',
  `labor_type` VARCHAR(16) NOT NULL COMMENT 'DAILY(日常劳动) / SERVICE(服务劳动) / PRO(专业劳动)',
  `title` VARCHAR(128) NOT NULL COMMENT '实践记录标题（专业劳动可作为实习故事初稿题目）',
  `content` MEDIUMTEXT NOT NULL COMMENT '实践总结/汇总阐述正文',
  `stage_updates` JSON DEFAULT NULL COMMENT '分阶段动态追加记录数组',
  `word_count` INT NOT NULL DEFAULT 0 COMMENT '去除空白字符后的纯文字字数',
  `image_urls` JSON NOT NULL COMMENT '汇总实拍照片URL列表（纯图片）',
  `occur_date` DATE NOT NULL COMMENT '实践日期',
  `location` VARCHAR(128) DEFAULT NULL COMMENT '实践地点',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_stu_sem_type` (`student_id`, `semester_code`, `labor_type`),
  KEY `idx_class_sem` (`class_id`, `semester_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学生平时图文实践动态记录库';

-- =============================================================================
-- 6. 预置 M2 演示与测试种子数据
-- =============================================================================

-- 6.1 山政官网爬虫源规则（5条：已实测校验通过的真实官网栏目 URL 与 CSS 选择器）
INSERT INTO `act_crawl_source`
  (`id`, `dept_id`, `source_name`, `base_url`, `list_url`, `item_selector`, `title_selector`, `date_selector`, `content_selector`, `keyword_whitelist`, `default_audit_status`, `consecutive_empty_count`, `last_crawl_at`, `last_crawl_msg`, `is_enabled`)
VALUES
  (1, NULL, '山东政法学院-山政公告', 'https://www.sdupsl.edu.cn', 'https://www.sdupsl.edu.cn/szgg1.htm', 'div.fanyeliebiao li.fanyeliebiaoli', 'a.fanyeliebiaolia', 'p.fanyeliebiaolip', 'div.v_news_content', '劳动,志愿,社会实践,三下乡,普法,法律援助,勤工助学,实习,招募,实践,大赛,讲坛,公益,征兵,竞赛,活动', 1, 0, '2026-12-17 15:30:00', '真实官网选择器校验通过', 1),
  (2, NULL, '校团委-社会实践专栏', 'https://tw.sdupsl.edu.cn', 'https://tw.sdupsl.edu.cn/ppgz/shsj.htm', 'table.winstyle253208 tr', 'a.c253208', 'span.timestyle253208', 'div.v_news_content', '实践,志愿,三下乡,普法,劳动,宣讲,社区,团校,法治,服务,青,学院', 1, 0, '2026-12-17 15:30:00', '真实官网选择器校验通过', 1),
  (3, 1, '法学院-学院通知公告', 'https://fxy.sdupsl.edu.cn', 'https://fxy.sdupsl.edu.cn/tzgg.htm', 'li:has(a[href*=info/])', 'a', 'span', 'div.v_news_content', '实践,志愿,实习,法律援助,普法,活动,招募,竞赛,工程,学风,奖', 1, 0, '2026-12-17 15:30:00', '真实官网选择器校验通过', 1),
  (4, NULL, '校团委-志愿服务专栏', 'https://tw.sdupsl.edu.cn', 'https://tw.sdupsl.edu.cn/ppgz/zyfw.htm', 'table.winstyle253208 tr', 'a.c253208', 'span.timestyle253208', 'div.v_news_content', '志愿,服务,社区,普法,实践,公益,义工,助学,宣讲,学院,我校', 1, 0, '2026-12-17 15:30:00', '真实官网选择器校验通过', 1),
  (5, NULL, '校团委-通知公告', 'https://tw.sdupsl.edu.cn', 'https://tw.sdupsl.edu.cn/tzgg.htm', 'table.winstyle253208 tr', 'a.c253208', 'span.timestyle253208', 'div.v_news_content', '劳动,志愿,社会实践,三下乡,西部计划,普法,实践,公益,招募,大赛,竞赛,活动,通知,征集', 1, 0, '2026-12-17 15:30:00', '真实官网选择器校验通过', 1);

-- 6.2 官网公开实践活动预置样例（4条实测采集自山东政法学院官网的真实可直达单页原文）
INSERT INTO `act_crawl_activity`
  (`id`, `source_id`, `title`, `source_dept`, `origin_url`, `url_hash`, `apply_url`, `publish_date`, `summary`, `is_pinned`, `audit_status`, `crawled_at`)
VALUES
  (1, 2, '传媒学院社会实践团队荣获2026年山东省“三下乡”齐文化专项实践活动二等展示团队', '校团委', 'https://tw.sdupsl.edu.cn/info/1020/8584.htm', 'cc3ea4d14285057514b0a2afd087bf7f', NULL, '2026-12-12', '为深入挖掘齐文化的时代价值，引导青年学生在文化寻访、基层服务中锤炼专业本领，山东政法学院传媒学院“齐风法韵，青传新声”实践团赴淄博市五个区县开展齐文化寻访、非遗调研和基层普法。', 1, 1, '2026-12-17 15:30:00'),
  (2, 2, '经济贸易法学院大学生法治辅导员走进多所小学开展宪法宣传教育活动', '校团委', 'https://tw.sdupsl.edu.cn/info/1020/8577.htm', 'ebd50243ea43e15293b36557ad62599a', NULL, '2026-12-08', '为扎实推进青少年宪法宣传教育，经济贸易法学院法律援助社先后走进清源小学、科航路学校、雅居园小学、大明湖小学四所学校，面向20个班级开展宪法宣传教育活动，覆盖学生900余名。', 1, 1, '2026-12-17 15:30:00'),
  (3, 3, '山东政法学院 法学院（单位）靛青工程项目开展成果公示表', '法学院', 'https://fxy.sdupsl.edu.cn/info/1046/8299.htm', '5943ddae444ff5da08404f3a170581d7', NULL, '2026-11-16', '法学院“学雷锋”志愿服务系列活动之“全民消防，生命至上”消防站参观实践活动成果公示，组织法学院学生赴济南市消防救援支队特勤大队二站开展实务实践。', 0, 1, '2026-12-17 15:30:00'),
  (4, 4, '外国语学院“法韵语行”志愿服务队赴姚家社区开展基层志愿服务活动', '校团委', 'https://tw.sdupsl.edu.cn/info/1021/8534.htm', 'a710fa42e4a339deece53700833377f6', NULL, '2026-11-09', '“法韵语行”志愿服务队走进姚家街道姚家社区，开展反诈科普宣传、特色优品助销系列志愿服务活动，切实筑牢社区反诈安全防线，赋能基层社会治理。', 0, 1, '2026-12-17 15:30:00');

-- 6.3 校内内部手动发布实践活动（2条：1条全校开放带动态表单，1条仅限法学1/2班）
INSERT INTO `act_internal_event`
  (`id`, `publisher_id`, `semester_code`, `title`, `cover_image_url`, `labor_type`, `description`, `location`, `event_start_time`, `event_end_time`, `signup_deadline`, `max_quota`, `current_count`, `scope_class_ids`, `ext_form_schema`, `status`)
VALUES
  (1, 1, '2026-2027-1', '“知行合一·书香校园”明德楼与校园绿地义务劳动实践日', NULL, 'DAILY', '组织在校本科生分组开展明德楼公共自习区清洁整理、校园落叶清扫与绿植养护劳动实践。请参加同学自备饮用水，按时集合签到，劳动结束后可在平台随时拍照上传平时图文记录。', '山东政法学院明德楼前广场', '2027-03-15 08:30:00', '2027-03-15 11:30:00', '2027-03-10 23:59:59', 50, 1, NULL, '[{"fieldKey":"clothSize","label":"志愿者马甲尺码","fieldType":"SELECT","required":true,"options":["S","M","L","XL","XXL"]},{"fieldKey":"specialty","label":"个人特长或分工意向","fieldType":"TEXT","required":false},{"fieldKey":"applyDoc","label":"报名承诺书/证明附件","fieldType":"FILE","required":false}]', 1),
  (2, 1, '2026-2027-1', '法学院“社区民法典普法咨询台”专业志愿服务队招募', NULL, 'PRO', '面向法学院2024级法学1班、2班定向招募普法宣讲志愿者，深入茂岭山社区开展防范电信网络诈骗与婚姻家庭继承专题普法宣讲，活动成果可直接沉淀为专业劳动实习故事素材。', '济南市历下区茂岭山社区法治广场', '2027-04-12 14:00:00', '2027-04-12 17:30:00', '2027-04-08 23:59:59', 20, 1, '[1, 2]', '[{"fieldKey":"lawTopic","label":"擅长普法宣讲主题","fieldType":"SELECT","required":true,"options":["防范电信诈骗","民法典婚姻家庭编","消费者权益保护","劳动合同纠纷"]},{"fieldKey":"experience","label":"既往模拟法庭或普法经历","fieldType":"TEXT","required":false}]', 1);

-- 6.4 预置示例报名记录（学生 王明远 2024010101 报名活动1与活动2）
INSERT INTO `act_internal_signup`
  (`id`, `event_id`, `student_id`, `class_id`, `contact_phone`, `ext_form_data`, `attachment_urls`, `signup_status`, `reject_reason`)
VALUES
  (1, 1, 4, 1, '15605310101', '{"clothSize":"L","specialty":"负责自习室书架整理与活动纪实拍照"}', '[]', 1, NULL),
  (2, 2, 4, 1, '15605310101', '{"lawTopic":"民法典婚姻家庭编","experience":"曾参与院级模拟法庭辩论赛并获三等奖"}', '[]', 1, NULL);

-- 6.5 预置学生平时图文实践动态记录（法学1班王明远 & 民商法1班周怀瑾，供教师跨班隔离验证）
INSERT INTO `prac_daily_log`
  (`id`, `student_id`, `class_id`, `academic_year`, `semester_code`, `linked_event_id`, `labor_type`, `title`, `content`, `stage_updates`, `word_count`, `image_urls`, `occur_date`, `location`)
VALUES
  (1, 4, 1, '2026-2027', '2026-2027-1', 1, 'DAILY', '宿舍内务焕新与明德楼公共自习区整理实践', '本周末我与室友共同开展了宿舍深度大扫除，并报名参与了学院组织的明德楼自习区整理志愿活动。从分类收纳书桌杂物、擦拭窗台玻璃到将错放的参考书目按学科归位，历时三个小时的劳动让我真切体会到整洁有序的学习生活环境来之不易，也在协作分工中增强了集体责任感。', '[{"stageId":"seed-stage-1","createdAt":"2026-10-05 16:30:00","note":"完成第一阶段书架清理与地面拖拭，共整理杂乱书籍四十余册。","images":[]}]', 124, '[]', '2026-10-05', '山东政法学院明德楼与学生公寓'),
  (2, 8, 3, '2026-2027', '2026-2027-1', NULL, 'SERVICE', '社区老年智能手机防诈骗志愿辅导服务', '周末随民商法学院志愿服务小组走进周边社区，协助社区老年居民识别常见保健品虚假宣传与电信诈骗套路，手把手教老人安装并开启国家反诈中心预警功能。看到老人们露出的安心笑容，我深刻感受到将所学法学知识转化为服务社会实际行动的价值所在。', '[]', 110, '[]', '2026-10-07', '济南市历下区文化东路社区');
