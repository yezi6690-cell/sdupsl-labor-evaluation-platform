# 大学生劳动教育修养评价与实践管理平台（山东政法学院）

[![Full-Stack CI](https://github.com/yezi6690-cell/sdupsl-labor-evaluation-platform/actions/workflows/ci.yml/badge.svg)](https://github.com/yezi6690-cell/sdupsl-labor-evaluation-platform/actions/workflows/ci.yml)

> **开箱即用 · 零环境一键全栈部署** | 纯图文轻量化双端自适应架构（PC 毛玻璃工作台 + 手机 H5 视图）  
> 📘 **[查看完整《网站使用说明书与全景功能介绍》](docs/网站使用说明书与功能介绍.md)** ｜ 📦 **[浏览内置《全场景实操演示素材包》](演示素材包/)**

本项目为**山东政法学院「大学生劳动教育修养评价与实践管理平台」**完整工程源码，涵盖：
- **架构与权限底座（M1）**：二级学院/学期/行政班级 7 年归档生命周期、“1 名教师绑定多班级”行级数据权限隔离（`@TeacherClassScope`）、毕业封存只读保护（`@CheckClassActive`）、`FastExcel` 批量导入与前端手机实拍 EXIF 自动摆正压缩组件（`<SmartImageUploader />`）；
- **双模式活动中心与平时记录库（M2）**：山政官网公开实践通知智能爬虫聚合、校内招募动态扩展表单并发抢报与一键 `.zip` 资料包导出、学生分阶段平时图文实践记录库；
- **《劳动修养评价手册》与标准 Word 引擎（M3）**：4 步图形化在线填报工作台、15 秒防抖自动存草稿、平时记录一键载入、中文全角标点智能规范化，以及基于 Apache POI `5.2.5` 的像素级标准 `.docx` 合成与 `SHA-256` 缓存引擎；
- **课程研学、分屏实时评分、红章讨论组与七幕年度报告（M4）**：双模在线课件阅读器、左右 65%/35% 分屏五维实时打分与全班一键打包归档（Word 手册文件夹 + 总评成绩单 Excel）、类“学习通”心得征集与朱砂红章师评、7 幕剧院式年度劳动成长报告与高清黑金典藏长图导出；
- **高定视觉与交互体验**：6 套特色视觉主题（支持鼠标触点圆形裁切扩散换肤，文字图标零抖动）与 `Ctrl + K` 全局 3D 键帽快捷搜索命令面板。

---

## 一、 一键部署测试指南（任何人克隆仓库即可直接运行）

### 方式 A：Docker 全栈一键部署（推荐 · 无需安装 Java / Maven / Node.js）

任何装有 **Docker**（Windows / macOS 安装 Docker Desktop，Linux 安装 Docker Engine + Compose 插件）的电脑或云服务器，执行以下 **3 行命令**即可拉起全套前后端与自动灌装好演示数据的数据库及对象存储：

```bash
git clone https://github.com/yezi6690-cell/sdupsl-labor-evaluation-platform.git
cd sdupsl-labor-evaluation-platform
docker compose up -d --build
```

> **快捷脚本**：Windows 用户可直接双击运行仓库根目录下的 **`deploy.bat`**；Linux / macOS 用户可直接执行 **`bash deploy.sh`**。

首次构建并启动完成后（约 1~3 分钟）：
1. **自动建库与灌装演示数据**：MySQL 8.0 自动按序执行 `sql/V1` ~ `sql/V5` 脚本，初始化全部 20 张业务表与全角色真实演示数据；
2. **自动合成并上传 32 份高清仿真图片与多格式课件**：后端容器启动时自动在 MinIO 创建公开桶 `labor-files`，并生成上传实名智慧树进度截图、三类劳动现场纪实图、烫金红章荣誉证书、资格证书及 `PDF / DOCX / PPTX` 教学课件；
3. **同源反向代理（云服务器 / 局域网手机零配置直连）**：前端 Nginx 统一通过同源路径代理 `/api/` 与 `/labor-files/`，**云服务器部署仅需在防火墙/安全组放行 `5173` 一个端口**（可通过复制 `.env.example` 为 `.env` 修改 `WEB_PORT=80` 等自定义端口），电脑或手机浏览器直接访问：
   - **平台 Web 工作台**：`http://localhost:5173`（云服务器访问 `http://<服务器公网IP>:5173`）
   - **Swagger 接口文档**：`http://localhost:8080/swagger-ui.html`（或同源 `http://localhost:5173/swagger-ui/index.html`）
   - *（可选）如需额外开启 Office PPT/Word 在线转换预览容器 `kkFileView`（端口 `8012`）*：执行 `docker compose --profile preview up -d --build`

---

### 方式 B：本地前后端源码热更新开发模式

如果您希望在本地 IDE 修改前后端代码并实时热更新（要求本机具备 **JDK 17+** 与 **Node.js 18+**）：

```bash
# 1. 仅启动底层基础设施容器（MySQL 13306 + Redis 6379 + MinIO 9000/9001）
docker compose up -d mysql redis minio
```

```powershell
# 2. 运行后端全量 15 项自动化集成测试并启动 Spring Boot (http://localhost:8080)
cd backend
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

```powershell
# 3. 启动前端 Vite 热更新开发服务器 (http://localhost:5173，已自动代理 /api 与 /labor-files)
cd frontend
npm install
npm run dev
```

---

## 二、 开箱预置测试账号一览（登录页支持一键点击填入）

打开登录页 `/login` 后，可直接点击页面下方的**快捷测试账号胶囊按钮**一键切换体验不同角色与权限隔离效果：

| 角色身份 | 登录账号 | 默认密码 | 姓名 | 权限范围与推荐测试亮点 |
| :--- | :--- | :--- | :--- | :--- |
| **超级管理员** | `admin` | `Admin@123456` | 系统超级管理员 | 全校学院/学期/7年归档管理、Excel 批量导入、校内活动动态表单与报名资料包 `.zip` 导出、山政官网爬虫中心 |
| **任课教师 A** | `T2026001` | `Teacher@123` | 张老师 | 法学院；绑定 **`2024级法学1班`、`2024级法学2班`** 及封存班。可体验左右分屏实时五维打分、全班手册+成绩单 `.zip` 打包、红章师评 |
| **任课教师 B** | `T2026002` | `Teacher@123` | 李老师 | 民商法学院；仅绑定 **`2024级民商法1班`**（可对比验证与张老师之间的严格跨班 `403` 数据隔离） |
| **标杆学生 1** | `2024010101` | `Student@123` | 王明远 | 法学1班；预置跨 7 个月平时记录、96 分定版手册、8 枚全解锁年度徽章，可直接测试 **导出标准 `.docx` 手册** 与 **七幕年度成长报告** |
| **待批阅学生** | `2024010102` | `Student@123` | 林知夏 | 法学1班；手册处于 `待批阅` 状态，适合配合张老师账号现场实测“分屏打分 / 退回修改”闭环 |
| **法学2班学生** | `2024010201` | `Student@123` | 陈思源 | 法学2班（另有同班学生 `2024010202` 赵清荷） |
| **标杆学生 2** | `2024020101` | `Student@123` | 周怀瑾 | 民商法1班；94.5 分定版手册与基层人民调解实践全套数据（另有同班草稿态学生 `2024020102` 苏婉宁） |
| **毕业封存校友** | `2022010101` | `Student@123` | 陆景行 | `2022级法学卓越1班`（处于 **`2-毕业封存只读期`**）：写操作触发 `@CheckClassActive` `403` 保护，但查阅下载定版 Word 手册与年度报告完全放行 |

---

## 三、 工程目录结构

```text
├── docker-compose.yml                              # 全栈一键容器编排：MySQL 8.0 + Redis 7.2 + MinIO + Backend + Frontend Nginx (+ 可选 kkFileView)
├── deploy.bat / deploy.sh                          # Windows / Linux / macOS 一键构建部署脚本
├── .env.example                                    # 端口与密钥环境变量自定义模板
├── docs/
│   └── 网站使用说明书与功能介绍.md                   # 完整角色操作指南、业务流程图与功能规范说明书
├── 演示素材包/                                      # 37 份现成可拖拽上传实测的 Excel 导入样表、PDF/PPTX 课件、EXIF 竖拍测试图、荣誉证书与师评库
├── sql/
│   ├── V1__init_foundation.sql                     # M1：组织架构、多班授课绑定与基础用户表 DDL
│   ├── V2__init_activities_and_logs.sql            # M2：官网爬虫源、校内招募活动/报名表、平时图文实践记录库 DDL
│   ├── V3__init_handbook_and_value_added.sql       # M3：评价手册主表、个人增值明细表、五维成绩评定表 DDL
│   ├── V4__init_teaching_discussion_and_report.sql # M4：教学资源打卡、互动讨论社区、年度成长总结报告快照表 DDL
│   └── V5__demo_full_showcase_seed.sql             # 全场景高仿真演示种子数据（自动由 MySQL 容器首次启动按序执行）
├── backend/                                        # Spring Boot 3.3 + Java 17 + MyBatis-Plus 3.5 + Sa-Token + FastExcel + Apache POI 5.2.5 + MinIO + Jsoup
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       ├── main/java/cn/edu/sdupsl/labor/
│       └── test/java/cn/edu/sdupsl/labor/          # M1~M4 共 15 项全链路自动化集成测试（含 OOXML Word 节点断言与 ZIP 归档校验）
└── frontend/                                       # Vue 3.4 + TypeScript + Vite 5 + Pinia + Element Plus + Vant 4 + ECharts 5
    ├── Dockerfile
    ├── nginx.conf                                  # SPA 路由兜底 + /api 与 /labor-files 同源反向代理
    └── src/
        ├── config/themes.ts                        # 6 大高定特色主题与鼠标触点圆形扩散换肤引擎
        ├── components/LucianCommandPalette.vue     # Ctrl+K 全局快捷搜索命令面板与 3D 物理键帽触发器
        ├── components/SmartImageUploader.vue       # 浏览器端 EXIF 自动纠偏与 Canvas 无感压缩上传底座
        ├── layouts/ResponsiveShell.vue             # PC 侧边栏工作台 + H5 底部 TabBar 双端响应式外壳
        └── views/                                  # 管理员 / 任课教师 / 学生全阶段实装业务视图
```

---

## 四、 常见问题与运维命令

- **查看容器运行与构建日志**：
  ```bash
  docker compose ps
  docker compose logs -f backend
  ```
- **彻底重置测试数据库与对象存储至初始演示状态**：
  ```bash
  docker compose down -v
  docker compose up -d --build
  ```
- **修改外部访问端口（例如部署在云服务器 `80` 端口）**：
  将 `.env.example` 复制为 `.env`，修改 `WEB_PORT=80` 后执行 `docker compose up -d` 即可。
