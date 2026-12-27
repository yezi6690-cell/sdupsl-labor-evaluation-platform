-- =============================================================================
-- 山东政法学院 - 大学生劳动教育修养评价与实践管理平台
-- 第三阶段（M3：《劳动修养评价手册》模块化填报与标准 Word 导出引擎）增量 DDL 与种子数据
-- 数据库版本：MySQL 8.0+ | 字符集：utf8mb4 / utf8mb4_general_ci
-- =============================================================================

SET NAMES utf8mb4;
USE `sdupsl_labor`;

DROP TABLE IF EXISTS `eval_grade`;
DROP TABLE IF EXISTS `eval_value_added`;
DROP TABLE IF EXISTS `eval_handbook`;

-- -----------------------------------------------------------------------------
-- 1. eval_handbook（学期《劳动修养评价手册》主表）
-- -----------------------------------------------------------------------------
CREATE TABLE `eval_handbook` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `student_id` BIGINT NOT NULL COMMENT '学生 user.id',
  `class_id` BIGINT NOT NULL COMMENT '冗余学生所属班级ID，接入 TeacherClassDataPermissionHandler',
  `semester_code` VARCHAR(16) NOT NULL COMMENT '学期编码，如 2026-2027-1',
  `theory_finished` TINYINT DEFAULT NULL COMMENT '智慧树视频完成情况：1-已完成, 0-未完成',
  `theory_screenshot_url` VARCHAR(512) DEFAULT NULL COMMENT '含个人信息的学习进度截图URL（1张）',
  `theory_essay` TEXT DEFAULT NULL COMMENT '理论学习心得感悟正文（正式提交要求纯文字>=200字）',
  `daily_source_log_id` BIGINT DEFAULT NULL COMMENT '关联导入的平时记录 prac_daily_log.id',
  `daily_title` VARCHAR(128) DEFAULT NULL COMMENT '日常劳动可选小标题',
  `daily_essay` TEXT DEFAULT NULL COMMENT '日常劳动文字阐述（正式提交要求纯文字>=200字）',
  `daily_images` JSON DEFAULT NULL COMMENT '日常劳动实拍佐证照片URL数组（1~5张）',
  `service_source_log_id` BIGINT DEFAULT NULL COMMENT '关联导入的平时记录 prac_daily_log.id',
  `service_title` VARCHAR(128) DEFAULT NULL COMMENT '服务劳动可选小标题',
  `service_essay` TEXT DEFAULT NULL COMMENT '服务劳动文字阐述（正式提交要求纯文字>=200字）',
  `service_images` JSON DEFAULT NULL COMMENT '服务劳动实拍佐证照片URL数组（1~5张）',
  `pro_source_log_id` BIGINT DEFAULT NULL COMMENT '关联导入的平时记录 prac_daily_log.id',
  `pro_story_title` VARCHAR(128) DEFAULT NULL COMMENT '专业劳动自拟题目（导出黑体四号加粗居中）',
  `pro_story_essay` MEDIUMTEXT DEFAULT NULL COMMENT '专业劳动实习故事正文（正式提交>=1500字、全角中文标点）',
  `pro_images` JSON DEFAULT NULL COMMENT '实习实拍照片结构数组 [{"url":"...","afterParagraph":2,"caption":""}]',
  `submit_status` TINYINT NOT NULL DEFAULT 0 COMMENT '0-草稿, 1-待批阅(已提交), 2-退回修改, 3-已评分, 4-毕业封存',
  `return_reason` VARCHAR(500) DEFAULT NULL COMMENT '退回修改原因（供阶段四批阅联动）',
  `content_hash` CHAR(64) DEFAULT NULL COMMENT '手册全量内容+增值项+评分快照SHA-256摘要',
  `exported_docx_url` VARCHAR(512) DEFAULT NULL COMMENT '最近一次生成的标准Word手册MinIO URL',
  `docx_sha256` CHAR(64) DEFAULT NULL COMMENT '生成的.docx文件字节流SHA-256校验值',
  `submitted_at` DATETIME DEFAULT NULL COMMENT '正式提交时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_stu_sem` (`student_id`, `semester_code`),
  KEY `idx_class_sem_status` (`class_id`, `semester_code`, `submit_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学期《劳动修养评价手册》主表';

-- -----------------------------------------------------------------------------
-- 2. eval_value_added（个人增值评价明细项表 — 三类合计上限10项）
-- -----------------------------------------------------------------------------
CREATE TABLE `eval_value_added` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `handbook_id` BIGINT NOT NULL COMMENT '关联 eval_handbook.id',
  `student_id` BIGINT NOT NULL COMMENT '学生 user.id',
  `category` VARCHAR(16) NOT NULL COMMENT '分类枚举：HONOR(荣誉奖项类) / CERT(资格证书类) / WORK(作品论文类)',
  `item_title` VARCHAR(255) NOT NULL COMMENT '文字描述，如 2025年获山东政法学院“鼎山特奖”',
  `proof_images` JSON NOT NULL COMMENT '证明扫描件/证明截图URL数组（每项1~3张）',
  `remark` VARCHAR(128) DEFAULT NULL COMMENT '备注',
  `sort_no` TINYINT NOT NULL DEFAULT 0 COMMENT '排序号',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_handbook_cat` (`handbook_id`, `category`, `sort_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='个人增值评价明细项表';

-- -----------------------------------------------------------------------------
-- 3. eval_grade（课程考核成绩评定表 — 本阶段只读展示与Word回填，阶段四实现教师打分）
-- -----------------------------------------------------------------------------
CREATE TABLE `eval_grade` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `handbook_id` BIGINT NOT NULL COMMENT '关联 eval_handbook.id',
  `teacher_id` BIGINT NOT NULL COMMENT '评分教师 user.id',
  `score_theory` DECIMAL(4,1) NOT NULL DEFAULT 0.0 COMMENT '理论学习得分 0~30',
  `score_daily` DECIMAL(4,1) NOT NULL DEFAULT 0.0 COMMENT '日常劳动得分 0~10',
  `score_service` DECIMAL(4,1) NOT NULL DEFAULT 0.0 COMMENT '服务劳动得分 0~10',
  `score_pro` DECIMAL(4,1) NOT NULL DEFAULT 0.0 COMMENT '专业劳动得分 0~30',
  `score_value_added` DECIMAL(4,1) NOT NULL DEFAULT 0.0 COMMENT '个人增值评价得分 0~20',
  `score_practice_sum` DECIMAL(4,1) NOT NULL DEFAULT 0.0 COMMENT '劳动实践小计 0~50',
  `score_total` DECIMAL(5,1) NOT NULL DEFAULT 0.0 COMMENT '课程考核总分 0~100',
  `section_comments` JSON DEFAULT NULL COMMENT '各模块分项评语JSON',
  `overall_comment` VARCHAR(1000) DEFAULT NULL COMMENT '教师总评寄语',
  `graded_at` DATETIME NOT NULL COMMENT '评分时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_grade_handbook` (`handbook_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='课程考核成绩评定表';

-- =============================================================================
-- 4. 预置 M3 种子数据（1份完全达标的待批阅手册 + 1份民商法1班草稿手册）
-- =============================================================================

INSERT INTO `eval_handbook`
  (`id`, `student_id`, `class_id`, `semester_code`,
   `theory_finished`, `theory_screenshot_url`, `theory_essay`,
   `daily_source_log_id`, `daily_title`, `daily_essay`, `daily_images`,
   `service_source_log_id`, `service_title`, `service_essay`, `service_images`,
   `pro_source_log_id`, `pro_story_title`, `pro_story_essay`, `pro_images`,
   `submit_status`, `submitted_at`)
VALUES
  (1, 4, 1, '2026-2027-1',
   1, 'http://localhost:9000/labor-files/handbook_img/seed_theory_progress.jpg',
   '通过本学期在“智慧树”平台系统学习大学生劳动教育系列课程，我对马克思主义劳动观与新时代工匠精神有了更为立体的认知。以往我常常将劳动狭义地理解为体力付出，而在逐章研学劳动与人的全面发展、法律职业伦理与社会分工等专题后，我深刻认识到，无论是维持日常生活秩序的家务整理，还是运用专业法学素养服务基层群众的实务工作，本质上都是创造社会价值、锤炼品格修养的重要途径。作为山东政法学院法学专业本科生，我更应当在今后的学习与实践中崇尚劳动、尊重劳动、热爱劳动，将严谨细致的劳动习惯融入法律研习与社会服务的每一个环节，在脚踏实地的付出中成长为德法兼修的新时代法治人才。',
   1, '整洁方寸之间的坚守——明德楼与宿舍劳动纪实',
   '本学期我坚持将日常劳动融入校园学习与生活的细微之处，并主动报名参加了明德楼公共自习区义务整理与学生公寓深度内务焕新实践。清晨八点半，我和同班同学准时抵达明德楼，领取抹布、扫帚与分类收纳筐后，按照分工对三楼自习室的桌面书架、窗台死角及公共走廊进行了彻底清理。起初我以为整理教室只是简单擦拭，真正动起手来才发现，想要把散落的参考资料按学科归位、清除桌面顽固污渍而不留水痕，同样需要耐心与方法。随后回到宿舍，我又对照内务标准重新规划了个人学习区，将法律典籍与笔记分门别类摆放，彻底清扫了床底积灰并清洗了窗帘与床单。经过三个多小时的挥汗劳作，原本略显凌乱的空间变得窗明几净。这次日常劳动让我真切体会到，井然有序的生活环境并非凭空而来，唯有亲力亲为、持之以恒，才能在柴米油盐与一屋一室的打理中沉淀专注与自律。',
   '["http://localhost:9000/labor-files/handbook_img/seed_daily_1.jpg","http://localhost:9000/labor-files/handbook_img/seed_daily_2.jpg"]',
   NULL, '法治微光润社区——茂岭山社区普法志愿服务记',
   '为将所学法学知识转化为服务群众的实际行动，我与法学院青年志愿者协会的伙伴一同走进济南市历下区茂岭山社区，开展了以“守好养老钱袋子，民法典伴您同行”为主题的普法志愿服务劳动。活动前两日，我们结合社区老年居民居多的特点，梳理了近年来高发的虚假保健品推销、冒充公检法电信诈骗以及民间借贷纠纷典型案例，精心设计并印制了大字版普法宣传折页。活动当天，我们清晨便协助社区工作人员搬运展板、搭建遮阳棚与布置咨询台，随后分组走入广场与楼栋花园，耐心为过往居民讲解防范电信诈骗要点，手把手指导多位老人安装并开启国家反诈中心来电预警功能。面对一位因网购保健品产生退货困扰的张阿姨，我运用《消费者权益保护法》和《民法典》合同编的相关规定，帮她逐条梳理了保留交易凭证与向监管部门维权的步骤。一天的志愿服务虽然嗓音微哑、脚步疲惫，但看到居民们安心的笑容，我深切感受到服务劳动所承载的社会温度与青年担当。',
   '["http://localhost:9000/labor-files/handbook_img/seed_service_1.jpg","http://localhost:9000/labor-files/handbook_img/seed_service_2.jpg"]',
   NULL, '卷宗里的民生温度——我在历下区法律援助中心的实习故事',
   '初秋的济南天高云淡，带着对法律实务工作的憧憬与一丝忐忑，我踏入了济南市历下区法律援助中心的大门，开启了为期四周的专业劳动见习之旅。在校园课堂里，法律往往呈现为条分缕析的法条体系与逻辑严密的案例分析；而真正坐到法律援助接待窗口的桌前，我才第一次直观感受到，每一份卷宗背后都连着普通家庭的急难愁盼，每一次严谨细致的法律劳动都直接关乎当事人的切身权益。\n报到的第一天，指导老师并没有急着让我接触复杂案件，而是交给我一项看似基础却极其考验耐心的工作——协助整理过去半年的民事法律援助结案卷宗。面对桌上摞得半人高的档案袋，我起初觉得无非是按时间排序、核对页码、装订成册。然而真正上手核查时，我才发现归档规范之严密远超想象：每一份卷宗必须严格按照申请审批表、经济困难状况说明、指派通知书、委托代理协议、起诉状、证据目录、庭审笔录、裁判文书以及结案回访单的顺序排列，骑缝章是否清晰、当事人签字日期是否前后吻合、证据副本有无缺页漏页，容不得半点疏忽。第一天下午，我就因为疏忽漏看了一份补充提交的工资流水清单，险些造成目录页码错位。指导老师没有责备我，只是指着卷宗封面语重心长地说：“卷宗是法律援助工作的生命线，几年后档案复查或当事人申诉，全凭这本厚厚的纸卷还原真相，容不得一点马虎。”这句话让我瞬间红了脸，也彻底端正了对待基础专业劳动的态度。此后三天，我逐页核对、仔细编目，共规范整理卷宗四十二册，实现了零差错通过中心复核。\n从第二周起，指导老师安排我随同值班律师参与窗口接待与电话法律咨询记录工作。令我印象最为深刻的是一位年过五旬的建筑工人老赵。那天上午，老赵攥着一叠皱巴巴的考勤表和几张微信转账截图走进接待室，神情焦急却又欲言又止。原来，他在某装修工程队干了四个多月瓦工，完工后包工头以发包方未结算工程款为由，拖欠了近一万八千元工资，如今电话不接、人也避而不见。因为没有签订书面劳动合同，老赵既担心官司打不赢，又付不起律师费，急得整宿睡不着觉。在值班律师的指导下，我先为老赵倒上一杯热水安抚情绪，随后逐项倾听他的陈述，并一笔一画做好接待笔录。在帮他梳理证据的过程中，我发现虽然缺少书面合同，但他的微信聊天记录里清楚记载了包工头安排进场施工、核对工日与承诺发薪的完整过程，且同班组的两位工友也愿意出具证人证言。对照《保障农民工工资支付条例》与《民事诉讼法》证据规则，我协助律师为老赵起草了法律援助申请材料、整理了按时间轴编排的微信截图证据清单，并帮助他计算了应得工资明细。\n递交立案材料前的那个傍晚，老赵特意再次来到窗口核对诉状内容。当他听完我逐段念完起诉状中清晰列明的事实理由与法律依据时，紧锁多日的眉头终于舒展开来，连声道谢说“原来我们打工人的公道，在纸上写得这么明白”。那一刻，我深深触摸到了法学专业劳动的独特价值：它不是冰冷的条文搬运，而是以严谨的逻辑、耐心的倾听和扎实的文书功底，为身处困境的普通人托起法治的尊严与希望。\n实习的第三周，我还有幸随承办律师前往历下区人民法院旁听了一起赡养费纠纷案件的庭审调解。庭审前，我协助律师反复核对当事人的医疗票据原件与银行明细，制作了简明直观的费用汇总对照表；庭审中，我认真观摩法官如何在法理与亲情之间寻找平衡点，记录双方争议焦点与质证要点。最终在多方努力下，子女与老人达成调解协议，一家人重归于好。走出法院大门时，夕阳正洒在庄严的国徽上，我翻开密密麻麻记满十几页的实习笔记本，心中满是沉甸甸的收获。\n四周的专业劳动实习转瞬即逝，但这段浸润着汗水与思考的经历却在我心中刻下了长久的印记。从最初整理卷宗时的手忙脚乱，到后来能够独立完成接待笔录、证据目录编排与起诉状初稿起草，我不仅锤炼了法律检索、文书写作与沟通协调等实务能力，更深刻体悟到“崇法尚德、精益求精”的劳动精神。未来的大学时光里，我将把在法律援助中心学到的严谨作风带回课堂，夯实法学专业根基，用脚踏实地的专业劳动践行山政学子的法治初心。',
   '[{"url":"http://localhost:9000/labor-files/handbook_img/seed_pro_1.jpg","afterParagraph":2,"caption":"整理民事法律援助结案卷宗"},{"url":"http://localhost:9000/labor-files/handbook_img/seed_pro_2.jpg","afterParagraph":4,"caption":"窗口接待记录与法律文书梳理"}]',
   1, '2026-10-18 15:30:00'),
  (2, 8, 3, '2026-2027-1',
   1, NULL, '本学期正在认真学习智慧树劳动教育课程，计划结合民商法专业实践继续完善心得感悟。',
   NULL, NULL, NULL, '[]',
   NULL, NULL, NULL, '[]',
   NULL, NULL, NULL, '[]',
   0, NULL);

INSERT INTO `eval_value_added`
  (`id`, `handbook_id`, `student_id`, `category`, `item_title`, `proof_images`, `remark`, `sort_no`)
VALUES
  (1, 1, 4, 'HONOR', '2025年获山东政法学院“鼎山特奖”二等奖学金', '["http://localhost:9000/labor-files/handbook_img/seed_honor_1.jpg"]', '校级奖励', 1),
  (2, 1, 4, 'HONOR', '2026年获法学院“明德杯”模拟法庭辩论赛三等奖', '["http://localhost:9000/labor-files/handbook_img/seed_honor_2.jpg"]', '院级竞赛', 2),
  (3, 1, 4, 'CERT', '2025年取得国家普通话水平测试二级甲等证书', '["http://localhost:9000/labor-files/handbook_img/seed_cert_1.jpg"]', '语言技能', 1),
  (4, 1, 4, 'CERT', '2026年取得中华人民共和国机动车驾驶证（C1）', '["http://localhost:9000/labor-files/handbook_img/seed_cert_2.jpg"]', '生活技能', 2),
  (5, 1, 4, 'WORK', '2026年在“青年山政”微信公众号发表普法文章《民法典与青年劳动修养》', '["http://localhost:9000/labor-files/handbook_img/seed_work_1.jpg"]', '校园媒体作品', 1);
