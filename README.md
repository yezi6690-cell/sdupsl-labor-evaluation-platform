# 大学生劳动教育修养评价与实践管理平台（山东政法学院）— 阶段交付说明（M1 + M2 + M3 + M4）

本项目为**山东政法学院「大学生劳动教育修养评价与实践管理平台」**研发工程，当前已完成 **M1（架构底座与班级级权限系统）**、**M2（双模式实践活动中心与平时图文实践记录库）**、**M3（《劳动修养评价手册》模块化填报工作台与标准 Word 导出引擎）** 与 **M4（教学资源学习、分屏实时评分、互动讨论组与学生年度成长报告）**。系统坚持**纯图文轻量化架构**（严禁视频上传与转码），一套响应式前端代码自适应 **PC Web 工作台（`>= 768px`）** 与 **手机浏览器 H5 视图（`< 768px`）**。

---

## 一、 工程目录结构

```text
├── docker-compose.yml                              # 本地基础设施编排：MySQL 8.0 + Redis 7.2 + MinIO + 可选 kkFileView
├── sql/
│   ├── V1__init_foundation.sql                     # M1：5张基础组织权限表 DDL 与预置师生/班级测试种子数据
│   ├── V2__init_activities_and_logs.sql            # M2：双轨活动中心与平时实践记录库 5 张增量表 DDL 与开箱种子数据
│   ├── V3__init_handbook_and_value_added.sql       # M3：评价手册主表、个人增值明细表、成绩评定表 DDL 与达标样例手册
│   └── V4__init_teaching_discussion_and_report.sql # M4：教学资源、打卡进度、讨论话题/帖子/回复/点赞、年度报告 7 张表与种子数据
├── backend/                                        # Spring Boot 3.3 + Java 17 + MyBatis-Plus 3.5 + Sa-Token + FastExcel + Apache POI 5.2.5 + MinIO + Jsoup
│   ├── pom.xml
│   ├── mvnw / mvnw.cmd
│   └── src/
│       ├── main/java/cn/edu/sdupsl/labor/
│       └── test/java/cn/edu/sdupsl/labor/
│           ├── Phase1FoundationIntegrationTest.java
│           ├── Phase2ActivityAndLogIntegrationTest.java
│           ├── Phase3HandbookAndDocxIntegrationTest.java
│           └── Phase4TeachingGradingAndReportIntegrationTest.java
└── frontend/                                       # Vue 3.4 + TypeScript + Vite 5 + Pinia + Element Plus + Vant 4 + ECharts 5
    ├── package.json
    └── src/
        ├── composables/useViewport.ts             # 全局 768px 视口断点响应式监听
        ├── layouts/ResponsiveShell.vue            # PC 侧边栏工作台 + H5 顶部栏/底部 TabBar 自适应外壳
        ├── utils/exifImageProcessor.ts            # 浏览器端 JPEG EXIF 旋转解析与 Canvas JPEG 0.85 压缩引擎
        ├── components/SmartImageUploader.vue      # PC 拖拽 + 手机相机拍照自动摆正无感压缩上传组件
        └── views/
            ├── admin/                             # M1 组织/班级/导入 + M2 校内活动与ZIP打包、官网爬虫监控
            ├── student/                           # M2 双模式实践活动中心/平时记录库 + M3 评价手册工作台 + M4 4页年度成长报告与长图生成
            ├── teacher/                           # M1 授课班级花名册 + M2 班级平时实践动态 + M3/M4 左右分屏实时评分与全班ZIP打包
            └── common/                            # M1 个人档案 + M4 实践课程资源中心/活动心得讨论组 + M5 归档运维占位页
```

---

## 二、 快速启动指南

### 1. 一键启动基础设施（MySQL 8.0 / Redis 7.2 / MinIO）

在仓库根目录下执行：

```bash
# 默认启动核心基础设施（MySQL / Redis / MinIO）
docker compose up -d

# 如需开启 Office 课件（PPT/PPTX/DOC/DOCX）在线转换预览容器 kkFileView（端口 8012），可加 --profile preview：
docker compose --profile preview up -d
```

- **MySQL 8.0**：宿主机映射端口 `13306`（避免与本机原生 MySQL `3306` 端口冲突，可通过 `MYSQL_HOST_PORT` 自定义），默认库 `sdupsl_labor`（`utf8mb4_general_ci`），容器首次初始化会自动挂载 `./sql` 目录，按字典序依次执行 `V1`、`V2`、`V3`、`V4` SQL 脚本（默认账号 `root` / `root123456`）。
  - *如已有运行中的旧数据库实例*：请按顺序手动增量执行：
    ```bash
    mysql -u root -p sdupsl_labor < sql/V2__init_activities_and_logs.sql
    mysql -u root -p sdupsl_labor < sql/V3__init_handbook_and_value_added.sql
    mysql -u root -p sdupsl_labor < sql/V4__init_teaching_discussion_and_report.sql
    ```
- **Redis 7.2**：端口 `6379`（持久化 Sa-Token 会话及 M2 内部活动抢报分布式锁 `lock:event:signup:{eventId}`）。
- **MinIO 对象存储**：API 端口 `9000`，Web 控制台 `http://localhost:9001`（默认账号 `minioadmin` / `minioadmin123`），自动创建 `labor-files` 桶并开启公开读策略。
- **kkFileView（可选预览服务）**：端口 `8012`，前端可通过环境变量 `VITE_KKFILEVIEW_URL=http://localhost:8012` 指定；未启动时 PDF 仍支持浏览器原生内嵌预览，PPT/Word 自动平滑降级为文件详情卡与直链下载，绝不白屏。

### 2. 启动后端服务（Spring Boot 3.3）

要求本地具备 **JDK 17+**（如机器安装多个 JDK，请将 `JAVA_HOME` 指向 JDK 17 或 21）：

```powershell
cd backend

# 运行 M1 + M2 + M3 + M4 全量自动化集成测试（15 项集成用例，含 Word OOXML 节点断言与 ZIP 归档校验）
.\mvnw.cmd test

# 启动后端主服务（默认监听 http://localhost:8080，定时爬虫每 2 小时巡检可通过 CRAWLER_SCHEDULE_ENABLED=false 关闭）
.\mvnw.cmd spring-boot:run
```

- **OpenAPI 3 在线接口文档**：`http://localhost:8080/swagger-ui.html`

### 3. 启动前端服务（Vue 3 + Vite 5 + ECharts 5）

要求本地具备 **Node.js 18+**：

```powershell
cd frontend

# 安装依赖（含 element-plus、vant、echarts）
npm install

# 启动本地开发服务器（默认监听 http://localhost:5173，已配置 /api 代理至 localhost:8080）
npm run dev

# 类型检查与生产环境构建
npm run build
```

---

## 三、 预置测试账号与密码表

| 角色 | 登录账号（学工号） | 姓名 | 初始密码 | 所属学院 / 班级权限范围说明 |
| :--- | :--- | :--- | :--- | :--- |
| **超级管理员** | `admin` | 系统超级管理员 | `Admin@123456` | 全校组织管理、FastExcel 导入、校内活动发布/ZIP打包、官网爬虫配置 |
| **任课教师 A** | `T2026001` | 张老师 | `Teacher@123` | 法学院；当前学期绑定 **2024级法学1班** + **2024级法学2班**（花名册与平时日志均严格隔离） |
| **任课教师 B** | `T2026002` | 李老师 | `Teacher@123` | 民商法学院；当前学期仅绑定 **2024级民商法1班** |
| **测试学生 1** | `2024010101` | 王明远 | `Student@123` | 法学院 · `2024级法学1班`（预置已报名活动与示例实践日志） |
| **测试学生 2** | `2024010102` | 林知夏 | `Student@123` | 法学院 · `2024级法学1班` |
| **测试学生 3** | `2024010201` | 陈思源 | `Student@123` | 法学院 · `2024级法学2班` |
| **测试学生 4** | `2024010202` | 赵清荷 | `Student@123` | 法学院 · `2024级法学2班` |
| **测试学生 5** | `2024020101` | 周怀瑾 | `Student@123` | 民商法学院 · `2024级民商法1班`（预置示例服务劳动日志，用于验证张老师越权 403 隔离） |
| **测试学生 6** | `2024020102` | 苏婉宁 | `Student@123` | 民商法学院 · `2024级民商法1班` |

---

## 四、 M1 ~ M4 核心功能验证指引

### M1：基础底座与班级级权限系统
1. **教师跨班行级权限隔离**：使用 `T2026001`（张老师）登录仅可见法学1班与法学2班；调用李老师所辖民商法1班（`classId=3`）的花名册或日志接口均严格返回 `HTTP 403 / code: 403`。
2. **7年归档周期与只读门禁**：管理员在【班级与归档周期】新建/编辑毕业日期时自动计算 `+3年` 档案保留截止日；将班级设为 `2-毕业封存只读期` 后，该班学生报名、取消报名、新建/修改日志均触发 `@CheckClassActive` `403` 拦截。
3. **FastExcel 模板与导入**：在【师生与批量导入】下载带学院/学期下拉校验的 `.xlsx` 模板，拖拽上传即可查看精确到 Excel 行号的导入明细报告。
4. **`<SmartImageUploader />` 实拍压缩底座**：支持 PC 多图拖拽与手机直接唤起相机拍照，纯前端解析 EXIF Orientation 摆正竖拍 90° 并等比限宽 `<= 1920px` 压缩为 `JPEG 0.85` 存入 MinIO。

### M2：双模式实践活动中心与平时图文实践记录库
1. **模式 A（山政官网公开活动爬虫与审核）**：
   - 管理员登录进入【官网爬虫与公开活动】维护各学院通知栏 CSS 选择器，可一键触发立即采集（自动将相对 URL 转为绝对 URL、按关键词白名单过滤、基于 32 位 MD5 `url_hash` 增量去重、嗅探详情页报名链接与附件下载链接；若连续空列表或异常 `>= 3` 次高亮“疑似网页改版预警”）。
   - 学生与教师在【实践活动中心 -> 官网公开实践】按发布部门/关键词检索并新窗口直达原通知或报名链接。
2. **模式 B（校内内部活动、并发抢报与一键 ZIP 打包）**：
   - 管理员在【校内活动与打包中心】通过可视化表单配置器添加文本/下拉/附件上传扩展字段并限定开放班级；点击【统计与打包】查看 ECharts 5 学院/班级报名分布图、驳回报名（同步释放名额），点击【一键打包下载报名资料 (.zip)】导出包含动态扩展列的 `FastExcel` 汇总表与按 `{班级}_{学号}_{姓名}_{字段名}_{原文件名}` 重命名归类的学生附件材料包。
   - 学生在【实践活动中心 -> 校内招募报名】填报动态表单与上传附件（Redis 分布式锁 + 数据库原子条件更新防超卖，截止前支持取消并兼容取消后重报）；在【我的报名】点击【去记实践日志】自动预填活动信息跳转日志库。
3. **平时图文实践记录库（学生积累 + 教师按班审阅）**：
   - 学生在【平时实践记录库】查看日常/服务/专业三维统计与《评价手册》达标参考线（日常/服务 `>= 200字`，专业 `>= 1500字`），随时新建日志或点击【+ 追加阶段动态】复用 `<SmartImageUploader />` 追加阶段随笔与实拍图，后端自动合并去重并重算纯文字字数（严禁视频链接）。
   - 教师在【班级平时实践动态】查看本人所教各班平时记录参与率与学生图文时间轴详情（严格受 `@TeacherClassScope` 隔离保护）。

### M3：《劳动修养评价手册》模块化填报与标准 Word (`.docx`) 导出引擎
1. **4步图形化填报工作台（学生端 `/student/handbook`）**：
   - 支持 **15 秒防抖自动保存草稿**、右侧物理隔离【参考范例】抽屉、从平时实践记录库一键载入（若原记录超 5 图支持自由勾选 1~5 张）、专业劳动【一键转为中文全角标点】（智能保护 `1.5`、`10:30` 不误转）、实时《个人增值评价明细表》汇总（强制 `<= 10 项` 上限）。
   - 正式提交时严格执行全量 6 项规范校验（防范例残留、理论/日常/服务 `>= 200` 字、专业实习故事 `>= 1500` 字 + 全角标点、图片 `1~5` 张、个人增值 `<= 10` 项），未达标项以可点击列表引导直达对应步骤修复；待批阅状态下支持学生撤回修改。
2. **像素级标准 Word (`.docx`) 导出与 `content_hash` 缓存**：
   - 使用 Apache POI `5.2.5` `XWPFDocument` 严格还原山政手册封面页、《手册使用说明》、三大板块带框表格、4 列纵向合并《个人增值评价明细表》及等比缩放实拍图排版；锁定正文 **宋体小四(12pt)、纯黑、1.5倍行距、首行缩进2字符、段前段后0磅** 与专业劳动题目 **黑体四号(14pt)加粗居中**。
   - 基于全量内容快照 `content_hash` 秒级命中 MinIO 缓存产物，配合 `Semaphore(8)` 并发渲染限流；且**毕业封存只读期班级（`lifecycle_status = 2`）写草稿被 `@CheckClassActive` 拦截返回 403，但查阅与导出 Word 正常放行**。
3. **教师端班级评价手册进度台（`/teacher/handbooks`）**：
   - 使用 `T2026001`（张老师）登录可查看所辖法学1/2班全员进度分布、在线查阅学生图文手册并一键下载标准 `.docx`，越权访问或导出李老师所辖民商法1班手册（`handbookId = 2`）严格返回 `403`。

### M4：实践教学资源、分屏实时评分、互动讨论组与年度成长报告
1. **实践课程资源中心（`/course-resources`）**：
   - 教师登录可发布外部教学视频超链接（严禁 `.mp4` 等原始视频文件）及 `PDF/PPTX/DOCX` 文档课件，多选绑定本人所教班级，查看各班“已学习/未学习”学生详细名单；
   - 学生登录仅可见本班开放资源，点击视频链接自动记录学习并跳转外部平台，点击课件自动打卡并弹出双模在线阅读器（PDF 浏览器原生内嵌预览，Office 课件支持 `kkFileView` 预览与离线详情卡降级）。
2. **教师左右分屏实时评分 & 全班一键 ZIP 打包（`/teacher/handbooks`）**：
   - 点击【⚡ 分屏批阅】打开左右 65%/35% 分屏批阅抽屉：左侧流式审阅整本手册图文与《个人增值评价明细表》，右侧 5 维度（`30+10+10+30+20=100`，`0.5` 步长）滑块实时核算、快捷评语标签、一键【退回重填】与【保存并批阅下一份】；
   - 评分完成后，`HandbookExportService` 自动感知 `content_hash` 变更并在导出 `.docx` 末页附带《课程考核成绩评定总表》；点击右上角【一键打包全班手册与成绩单 (.zip)】自动流式输出全班 `FastExcel` 总评成绩单 `.xlsx` + `学生评价手册Word/` 全班 `.docx` 归档包。
3. **类“学习通”活动心得征集与互动讨论组（`/discussions`）**：
   - 教师发起面向所辖班级的心得征集话题并查看班级发言率与未发帖名单；学生发布纯图文心得帖（最多 6 张图，禁视频）、点赞、二级楼中楼评论，并可将本人心得帖一键【同步至平时实践记录库】；教师支持置顶、加精、撰写专属红章点评与删帖治理（严格执行跨班 403 隔离与毕业封存 `@CheckClassActive` 写拦截）。
4. **学生专属 4 页式年度劳动成长总结报告（`/student/annual-report`）**：
   - 按学年实时聚合报名活动、平时记录、累计字数、实拍瞬间、课程学习、五维能力 `ECharts` 雷达图、荣誉称号徽章、个人增值勋章墙、讨论精华与任课教师真实评语，支持 4 页卡片翻阅 / 全景长卷切换与原生 HTML5 Canvas 2D【一键生成高清分享长图 (PNG)】（支持下载及回传归档）；毕业封存期校友依然可正常读取与生成历史学年报告。
