-- =============================================================================
-- 山东政法学院 - 大学生劳动教育修养评价与实践管理平台
-- 第四阶段（M4：教学资源学习、分屏实时评分、互动讨论组与学生年度成长报告）增量 DDL 与种子数据
-- 数据库版本：MySQL 8.0+ | 字符集：utf8mb4 / utf8mb4_general_ci
-- =============================================================================

SET NAMES utf8mb4;
USE `sdupsl_labor`;

DROP TABLE IF EXISTS `rep_annual_summary`;
DROP TABLE IF EXISTS `disc_like`;
DROP TABLE IF EXISTS `disc_reply`;
DROP TABLE IF EXISTS `disc_post`;
DROP TABLE IF EXISTS `disc_topic`;
DROP TABLE IF EXISTS `edu_resource_progress`;
DROP TABLE IF EXISTS `edu_resource`;

-- -----------------------------------------------------------------------------
-- 1. edu_resource（教学视频外链与课件文件表 — 严禁上传视频文件）
-- -----------------------------------------------------------------------------
CREATE TABLE `edu_resource` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `teacher_id` BIGINT NOT NULL COMMENT '发布教师 user.id',
  `semester_code` VARCHAR(16) NOT NULL COMMENT '所属学期编码，如 2026-2027-1',
  `res_type` VARCHAR(16) NOT NULL COMMENT '资源类型：VIDEO_LINK(外部教学视频超链接) / FILE(课件文档)',
  `title` VARCHAR(200) NOT NULL COMMENT '资源标题',
  `description` VARCHAR(500) DEFAULT NULL COMMENT '学习导读说明',
  `url` VARCHAR(512) NOT NULL COMMENT '外部视频网页URL 或 MinIO课件URL',
  `file_ext` VARCHAR(16) DEFAULT NULL COMMENT '课件扩展名：pdf/ppt/pptx/doc/docx（VIDEO_LINK为NULL）',
  `file_size` BIGINT NOT NULL DEFAULT 0 COMMENT '课件字节大小',
  `target_class_ids` JSON NOT NULL COMMENT '可见授课班级ID数组（必须属于该教师绑定的班级）',
  `is_required` TINYINT NOT NULL DEFAULT 1 COMMENT '1-必修参看, 0-选修拓展',
  `view_count` INT NOT NULL DEFAULT 0 COMMENT '累计参看人次',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1-已发布, 0-已下架',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_teacher_sem` (`teacher_id`, `semester_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='教学视频外链与课件文件表';

-- -----------------------------------------------------------------------------
-- 2. edu_resource_progress（学生教学资源学习打卡记录表）
-- -----------------------------------------------------------------------------
CREATE TABLE `edu_resource_progress` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `resource_id` BIGINT NOT NULL COMMENT '关联 edu_resource.id',
  `student_id` BIGINT NOT NULL COMMENT '学生 user.id',
  `class_id` BIGINT NOT NULL COMMENT '学生所属班级ID',
  `view_times` INT NOT NULL DEFAULT 1 COMMENT '参看次数',
  `first_learned_at` DATETIME NOT NULL COMMENT '首次参看时间',
  `last_learned_at` DATETIME NOT NULL COMMENT '最近参看时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_res_stu` (`resource_id`, `student_id`),
  KEY `idx_res_class` (`resource_id`, `class_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学生教学资源学习打卡记录表';

-- -----------------------------------------------------------------------------
-- 3. disc_topic（活动心得征集话题表 — 类学习通讨论组）
-- -----------------------------------------------------------------------------
CREATE TABLE `disc_topic` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `teacher_id` BIGINT NOT NULL COMMENT '发起教师 user.id',
  `semester_code` VARCHAR(16) NOT NULL COMMENT '所属学期编码',
  `linked_event_id` BIGINT DEFAULT NULL COMMENT '可选关联的校内实践活动 act_internal_event.id',
  `labor_type` VARCHAR(16) DEFAULT NULL COMMENT '关联劳动类型：DAILY / SERVICE / PRO',
  `title` VARCHAR(200) NOT NULL COMMENT '话题标题，如 2026秋季社区普法志愿服务心得征集',
  `prompt_content` TEXT NOT NULL COMMENT '征集要求与讨论引导语',
  `target_class_ids` JSON NOT NULL COMMENT '参与讨论的所辖班级ID数组',
  `deadline` DATETIME DEFAULT NULL COMMENT '发言征集截止时间（为空则长期开放）',
  `post_count` INT NOT NULL DEFAULT 0 COMMENT '主帖总数',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1-开放中, 2-已结题锁定',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_teacher_sem` (`teacher_id`, `semester_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='活动心得征集话题表';

-- -----------------------------------------------------------------------------
-- 4. disc_post（学生图文心得主帖表 — 纯图片无视频）
-- -----------------------------------------------------------------------------
CREATE TABLE `disc_post` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `topic_id` BIGINT NOT NULL COMMENT '关联 disc_topic.id',
  `student_id` BIGINT NOT NULL COMMENT '发帖人 user.id',
  `class_id` BIGINT NOT NULL COMMENT '冗余班级ID',
  `content` TEXT NOT NULL COMMENT '心得正文',
  `image_urls` JSON DEFAULT NULL COMMENT '实拍配图URL数组（0~6张，严禁视频扩展名）',
  `is_pinned` TINYINT NOT NULL DEFAULT 0 COMMENT '教师置顶：1-是, 0-否',
  `is_featured` TINYINT NOT NULL DEFAULT 0 COMMENT '教师加精：1-精华帖, 0-普通',
  `teacher_comment` VARCHAR(500) DEFAULT NULL COMMENT '教师专属红章点评内容',
  `teacher_comment_at` DATETIME DEFAULT NULL COMMENT '教师点评时间',
  `like_count` INT NOT NULL DEFAULT 0 COMMENT '点赞数',
  `reply_count` INT NOT NULL DEFAULT 0 COMMENT '回复总数',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_topic_pin_feat` (`topic_id`, `is_pinned`, `is_featured`, `created_at`),
  KEY `idx_topic_class_stu` (`topic_id`, `class_id`, `student_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学生图文心得主帖表';

-- -----------------------------------------------------------------------------
-- 5. disc_reply（讨论组二级楼中楼回复表）
-- -----------------------------------------------------------------------------
CREATE TABLE `disc_reply` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `post_id` BIGINT NOT NULL COMMENT '关联 disc_post.id',
  `topic_id` BIGINT NOT NULL COMMENT '关联 disc_topic.id',
  `user_id` BIGINT NOT NULL COMMENT '回复人（学生或教师）',
  `role_type` VARCHAR(16) NOT NULL COMMENT 'TEACHER / STUDENT / ADMIN',
  `parent_reply_id` BIGINT DEFAULT NULL COMMENT '父回复ID（一级评论为NULL，二级楼中楼指向一级评论ID）',
  `reply_to_user_id` BIGINT DEFAULT NULL COMMENT '被回复人 user.id',
  `content` VARCHAR(1000) NOT NULL COMMENT '回复正文',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_post_created` (`post_id`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='讨论组二级楼中楼回复表';

-- -----------------------------------------------------------------------------
-- 6. disc_like（主帖点赞防重表）
-- -----------------------------------------------------------------------------
CREATE TABLE `disc_like` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `post_id` BIGINT NOT NULL COMMENT '关联 disc_post.id',
  `user_id` BIGINT NOT NULL COMMENT '点赞用户 user.id',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_post_user` (`post_id`, `user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='主帖点赞防重表';

-- -----------------------------------------------------------------------------
-- 7. rep_annual_summary（学生年度劳动成长总结报告快照表）
-- -----------------------------------------------------------------------------
CREATE TABLE `rep_annual_summary` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `student_id` BIGINT NOT NULL COMMENT '学生 user.id',
  `class_id` BIGINT NOT NULL COMMENT '冗余班级ID',
  `year_label` VARCHAR(16) NOT NULL COMMENT '学年编码，如 2026-2027',
  `metrics_json` JSON NOT NULL COMMENT '完整聚合指标快照JSON',
  `teacher_quote` TEXT DEFAULT NULL COMMENT '摘录的任课教师真实评语或红章点评',
  `summary_text` TEXT NOT NULL COMMENT '生成的个性化年度成长寄语总结',
  `poster_img_url` VARCHAR(512) DEFAULT NULL COMMENT '上传归档的年度长图海报MinIO URL',
  `generated_at` DATETIME NOT NULL COMMENT '最近生成时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_stu_year` (`student_id`, `year_label`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学生年度劳动成长总结报告快照表';

-- =============================================================================
-- 8. 预置 M4 种子数据（张老师 T2026001 面向法学1班、2班的教学资源与讨论话题闭环）
-- =============================================================================

-- 8.1 教学资源：1条外部视频链接 + 1份PDF导学课件
INSERT INTO `edu_resource`
  (`id`, `teacher_id`, `semester_code`, `res_type`, `title`, `description`, `url`, `file_ext`, `file_size`, `target_class_ids`, `is_required`, `view_count`, `status`)
VALUES
  (1, 2, '2026-2027-1', 'VIDEO_LINK', '智慧树《新时代大学生劳动教育与法治修养》专题公开课', '请法学1班、2班同学结合课程前四章内容完成视频学习，并重点思考法治实践中的工匠精神与职业伦理。', 'https://www.zhihuishu.com/', NULL, 0, '[1, 2]', 1, 1, 1),
  (2, 2, '2026-2027-1', 'FILE', '山东政法学院《劳动修养评价手册》填写规范与优秀案例导学.pdf', '涵盖理论感悟、日常/服务/专业三类实践撰写要点、全角标点规范及个人增值材料整理清单，支持网页端在线阅读。', 'http://localhost:9000/labor-files/courseware/seed_labor_guide.pdf', 'pdf', 524288, '[1, 2]', 1, 1, 1);

-- 8.2 学习进度预置：法学1班 王明远(id=4) 已学习资源1
INSERT INTO `edu_resource_progress`
  (`id`, `resource_id`, `student_id`, `class_id`, `view_times`, `first_learned_at`, `last_learned_at`)
VALUES
  (1, 1, 4, 1, 1, '2026-10-12 09:20:00', '2026-10-12 09:20:00');

-- 8.3 活动心得征集话题：张老师(id=2) 面向法学1班、2班发起社区普法志愿服务心得征集
INSERT INTO `disc_topic`
  (`id`, `teacher_id`, `semester_code`, `linked_event_id`, `labor_type`, `title`, `prompt_content`, `target_class_ids`, `deadline`, `post_count`, `status`)
VALUES
  (1, 2, '2026-2027-1', 2, 'SERVICE', '2026秋季“社区民法典普法志愿服务”心得征集', '请参与茂岭山社区普法志愿服务或周边法律援助实践的同学，在此分享真实的服务瞬间与心得体会（配图1~6张，纯图文），欢迎同学间点赞互评，优质图文可直接同步至平时实践记录库！', '[1, 2]', '2027-06-30 23:59:59', 1, 1);

-- 8.4 示例学生图文主帖 + 教师置顶加精红章点评 + 二级楼中楼互动
INSERT INTO `disc_post`
  (`id`, `topic_id`, `student_id`, `class_id`, `content`, `image_urls`, `is_pinned`, `is_featured`, `teacher_comment`, `teacher_comment_at`, `like_count`, `reply_count`)
VALUES
  (1, 1, 4, 1, '周末随法学院志愿服务队前往茂岭山社区开展“民法典护航银龄生活”普法宣讲。我们提前印制了大字版防诈骗折页，并协助十余位社区老人安装开启国家反诈中心来电预警。在与居民面对面交流中，我深刻体会到法条只有真正回应群众急难愁盼，才具备直抵人心的力量。', '["http://localhost:9000/labor-files/handbook_img/seed_service_1.jpg"]', 1, 1, '案例鲜活、思考真切，能够紧扣老年居民反诈痛点将民法典知识通俗化表达，是法学专业与服务劳动深度融合的典范！', '2026-10-19 10:15:00', 1, 2);

INSERT INTO `disc_reply`
  (`id`, `post_id`, `topic_id`, `user_id`, `role_type`, `parent_reply_id`, `reply_to_user_id`, `content`)
VALUES
  (1, 1, 1, 5, 'STUDENT', NULL, NULL, '大字版防诈骗折页的创意太贴心了！上次我们在社区宣讲时也有很多老人反馈普通字号看不清，下次我们也借鉴这个做法。'),
  (2, 1, 1, 4, 'STUDENT', 1, 5, '谢谢知夏同学！折页排版模板我整理好发群里，大家下次社区服务可以直接套用。');

INSERT INTO `disc_like`
  (`id`, `post_id`, `user_id`)
VALUES
  (1, 1, 5);
