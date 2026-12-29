package cn.edu.sdupsl.labor.config;

import cn.edu.sdupsl.labor.dto.excel.StudentExcelRow;
import cn.edu.sdupsl.labor.dto.excel.TeacherBindExcelRow;
import cn.edu.sdupsl.labor.service.MinioFileService;
import cn.idev.excel.FastExcel;
import org.apache.poi.sl.usermodel.ShapeType;
import org.apache.poi.xslf.usermodel.*;
import org.apache.poi.xwpf.usermodel.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 启动期 MinIO 全场景演示资源初始化与本地《演示素材包》物理文件生成器（仅非测试环境执行）：
 * 1. 确保 labor-files 桶存在并具备公开读策略；
 * 2. 自动生成并上传全场景仿真课件（PDF / DOCX / PPTX）、活动报名申请表 PDF、
 *    智慧树学习进度仿真截图、4类现场劳动实拍纪实图、烫金红章荣誉证书及资格证书/公众号作品图；
 * 3. 同步在项目根目录生成物理文件夹《演示素材包/》（含可拖拽导入的 FastExcel 样表、带真实 EXIF Orientation=6
 *    旋转元数据的竖拍测试图及全套可上传文档/图片），供现场实操上传与全流程功能演示。
 */
@Component
@Profile("!test")
public class SeedMinioAssetInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedMinioAssetInitializer.class);

    private final MinioFileService minioFileService;

    public SeedMinioAssetInitializer(MinioFileService minioFileService) {
        this.minioFileService = minioFileService;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            Map<String, byte[]> generatedAssets = buildAllBinaryAssets();
            boolean synced = false;
            for (int attempt = 1; attempt <= 15; attempt++) {
                try {
                    minioFileService.ensureDefaultBucket();
                    uploadMissingAssetsToMinio(generatedAssets);
                    synced = true;
                    break;
                } catch (Exception minioEx) {
                    log.info("Waiting for MinIO service readiness (attempt {}/15): {}", attempt, minioEx.getMessage());
                    Thread.sleep(2000L);
                }
            }
            if (!synced) {
                log.warn("MinIO did not become ready within 30s; showcase media sync skipped.");
            }
            if (!"false".equalsIgnoreCase(System.getenv("EXPORT_LOCAL_DEMO_PACK"))) {
                exportPhysicalDemoAssetPack(generatedAssets);
            }
        } catch (Exception ex) {
            log.warn("Showcase asset initialization encountered an issue: {}", ex.getMessage(), ex);
        }
    }

    private Map<String, byte[]> buildAllBinaryAssets() throws IOException {
        Map<String, byte[]> map = new LinkedHashMap<>();

        // ==================== 1. 教学课件资源（PDF x 2 + DOCX + PPTX） ====================
        map.put("courseware/seed_labor_guide.pdf", buildHandbookGuidePdf());
        map.put("courseware/sdupsl_labor_syllabus_2026.pdf", buildSyllabusPdf());
        map.put("courseware/handbook_high_score_guide.docx", buildHighScoreGuideDocx());
        map.put("courseware/grassroots_legal_practice_slides.pptx", buildLegalPracticeSlidesPptx());

        // ==================== 2. 校内活动学生报名附件 PDF / DOCX ====================
        map.put("signup_att/apply_wangmingyuan_pufa.pdf", buildSignupApplicationPdf(
                "山东政法学院校内实践活动报名申请表",
                "法学院“社区民法典普法咨询台”专业志愿服务队",
                "王明远", "2024010101", "法学院 · 2024级法学1班", "15605310101",
                "曾获院级模拟法庭辩论赛三等奖，熟悉《民法典》婚姻家庭编、继承编及老年人防范电信网络诈骗实务案例，申请担任社区咨询台主讲与反诈折页编撰志愿者。"
        ));
        map.put("signup_att/apply_linzhixia_pufa.pdf", buildSignupApplicationPdf(
                "山东政法学院校内实践活动报名申请表",
                "法学院“社区民法典普法咨询台”专业志愿服务队",
                "林知夏", "2024010102", "法学院 · 2024级法学1班", "15605310102",
                "担任班级团支书，具备良好的群众沟通与摄影采编能力，申请负责现场居民法律咨询引导、普法宣讲登记及图文纪实工作。"
        ));
        map.put("signup_att/apply_zhouhuaijin_library.pdf", buildSignupApplicationPdf(
                "山东政法学院校内实践活动报名承诺书",
                "“知行合一·书香山政”图书馆法学古籍编目与自习区焕新行动",
                "周怀瑾", "2024020101", "民商法学院 · 2024级民商法1班", "15605310301",
                "本人承诺严格遵守校图书馆古籍文献保护规程，按时到岗参与民商法典籍索书号核对、破损书页登记与阅览室环境清洁整理。"
        ));

        // ==================== 3. 智慧树在线课程 100% 实名学习进度截图 ====================
        map.put("handbook_img/seed_theory_progress.jpg",
                renderZhihuishuProgressJpeg("王明远", "2024010101", "法学院 · 2024级法学1班", "98.5"));
        map.put("handbook_img/seed_theory_zhouhuaijin.jpg",
                renderZhihuishuProgressJpeg("周怀瑾", "2024020101", "民商法学院 · 2024级民商法1班", "96.0"));
        map.put("handbook_img/seed_theory_linzhixia.jpg",
                renderZhihuishuProgressJpeg("林知夏", "2024010102", "法学院 · 2024级法学1班", "95.0"));
        map.put("handbook_img/seed_theory_chensiyuan.jpg",
                renderZhihuishuProgressJpeg("陈思源", "2024010201", "法学院 · 2024级法学2班", "94.0"));
        map.put("handbook_img/seed_theory_suwanning.jpg",
                renderZhihuishuProgressJpeg("苏婉宁", "2024020102", "民商法学院 · 2024级民商法1班", "93.5"));

        // ==================== 4. 三类劳动现场实拍仿真纪实图集（12幅不同场景） ====================
        map.put("handbook_img/seed_daily_1.jpg", renderFieldPhotoJpeg(
                "日常劳动 · 校园公共空间维护", "明德楼公共自习区图书归类与桌面深度清洁",
                "2026.10.05 09:15 · 山东政法学院明德楼三层", "分类收纳散落法学参考书 46 册 · 无尘化擦拭自习桌椅 60 套",
                new Color(12, 74, 110), new Color(14, 165, 233), 1));
        map.put("handbook_img/seed_daily_2.jpg", renderFieldPhotoJpeg(
                "日常劳动 · 文明宿舍内务焕新", "学生公寓书架分科收纳与卫生死角彻底清扫",
                "2026.10.18 15:20 · 山东政法学院学生公寓6号楼", "按民法、刑法、诉讼法规范建档 · 阳台绿植修剪与地面消毒",
                new Color(17, 94, 89), new Color(20, 184, 166), 2));
        map.put("practice_img/demo_daily_3.jpg", renderFieldPhotoJpeg(
                "日常劳动 · 校园护林与生态养护", "鼎山广场秋季落叶清扫与法治文化碑廊擦拭",
                "2026.11.08 08:40 · 山东政法学院鼎山文化广场", "清理绿化带枯枝落叶 12 袋 · 擦拭法治名言石刻长廊",
                new Color(22, 101, 52), new Color(74, 222, 128), 3));
        map.put("practice_img/demo_daily_4.jpg", renderFieldPhotoJpeg(
                "日常劳动 · 食育文化与帮厨体验", "学校第一餐厅后厨择菜备餐与“光盘行动”文明督导",
                "2026.11.22 11:10 · 山东政法学院第一学生食堂", "协助后厨分拣清洗时令蔬菜 · 午间餐盘回收引导服务 2.5 小时",
                new Color(154, 52, 18), new Color(251, 146, 60), 4));

        map.put("handbook_img/seed_service_1.jpg", renderFieldPhotoJpeg(
                "服务劳动 · 社区民法典普法", "茂岭山社区“守好养老钱袋子”反诈普法咨询台",
                "2026.10.24 14:30 · 济南市历下区茂岭山社区广场", "发放自制大字版反诈折页 120 份 · 现场解答居民民间借贷与继承咨询",
                new Color(146, 64, 14), new Color(245, 158, 11), 5));
        map.put("handbook_img/seed_service_2.jpg", renderFieldPhotoJpeg(
                "服务劳动 · 银龄数字助老", "手把手协助社区高龄老人开启国家反诈来电预警",
                "2026.10.24 16:05 · 历下区茂岭山社区党群服务中心", "一对一辅导智能手机防诈设置 18 人次 · 建立青年普法联络卡",
                new Color(159, 18, 57), new Color(244, 63, 94), 6));
        map.put("practice_img/demo_service_3.jpg", renderFieldPhotoJpeg(
                "服务劳动 · 书香山政古籍整理", "校图书馆法学特藏阅览室典籍索书号核校与上架",
                "2026.11.15 14:00 · 山东政法学院图书馆四层法学馆", "核校民商法与经济法馆藏期刊 320 册 · 修复松动书标 45 处",
                new Color(30, 58, 138), new Color(96, 165, 250), 7));
        map.put("practice_img/demo_service_4.jpg", renderFieldPhotoJpeg(
                "服务劳动 · 法治护苗公益课堂", "走进济南特殊教育中心开展青少年宪法启蒙志愿宣讲",
                "2026.12.04 09:50 · 济南市国家宪法日青年志愿行动", "以情景剧演绎校园防欺凌与未成年人保护法 · 获校团委通报表扬",
                new Color(107, 33, 168), new Color(192, 132, 252), 8));

        map.put("handbook_img/seed_pro_1.jpg", renderFieldPhotoJpeg(
                "专业劳动 · 法律援助实务见习", "济南市历下区法律援助中心民事结案卷宗编目归档",
                "2026.11.06 10:20 · 历下区法律援助中心档案室", "严格按诉讼文书、证据目录、庭审笔录顺序零差错装订归档 42 册",
                new Color(23, 37, 84), new Color(59, 130, 246), 9));
        map.put("handbook_img/seed_pro_2.jpg", renderFieldPhotoJpeg(
                "专业劳动 · 农民工维权窗口接访", "协助值班律师接待讨薪务工人员并梳理微信证据清单",
                "2026.11.19 15:45 · 历下区法律援助中心三号接待窗口", "运用《保障农民工工资支付条例》起草起诉状初稿与工时核算表",
                new Color(49, 46, 129), new Color(129, 140, 248), 10));
        map.put("practice_img/demo_pro_3.jpg", renderFieldPhotoJpeg(
                "专业劳动 · 街道人民调解跟班", "文化东路司法所物业与邻里合同纠纷诉前调解记录",
                "2026.11.28 14:15 · 历下区文化东路街道人民调解委员会", "协助制作调解笔录 6 份 · 促成漏水赔偿纠纷当场握手言和",
                new Color(19, 78, 74), new Color(45, 212, 191), 11));
        map.put("practice_img/demo_pro_4.jpg", renderFieldPhotoJpeg(
                "专业劳动 · 模拟法庭庭审实训", "山东政法学院大模拟法庭庭前证据交换与书记员实训",
                "2026.12.11 19:00 · 山东政法学院法学实验教学中心", "全程担任民事借贷庭审书记员 · 规范输出 4200 字庭审笔录",
                new Color(88, 28, 135), new Color(168, 85, 247), 12));

        // ==================== 5. 烫金红章荣誉证书 + 资格证书 + 公众号发表作品 ====================
        map.put("handbook_img/seed_honor_1.jpg", renderHonorCertificateJpeg(
                "王明远", "法学院 2024级法学1班",
                "在 2025—2026 学年德智体美劳综合测评中表现优异，荣获山东政法学院“鼎山特奖”二等奖学金。",
                "山东政法学院学生工作处", "二〇二六年十月"));
        map.put("handbook_img/seed_honor_2.jpg", renderHonorCertificateJpeg(
                "王明远", "法学院 2024级法学1班",
                "在法学院第十四届“明德杯”模拟法庭辩论赛中逻辑严密、表现突出，荣获团体三等奖暨优秀书状奖。",
                "山东政法学院法学院", "二〇二六年十一月"));
        map.put("handbook_img/seed_honor_3.jpg", renderHonorCertificateJpeg(
                "周怀瑾", "民商法学院 2024级民商法1班",
                "在 2026 年暑期“三下乡”法治宣讲社会实践活动中表现突出，获评校级“社会实践先进个人”荣誉称号。",
                "共青团山东政法学院委员会", "二〇二六年十月"));

        map.put("handbook_img/seed_cert_1.jpg", renderCredentialOrArticleJpeg(
                "CERT", "国家普通话水平测试等级证书", "持证人：王明远  ·  测试成绩：89.4 分",
                "核定等级：二级甲等  ·  证书编号：37202605310842  ·  山东省语言文字工作委员会",
                new Color(6, 95, 70)));
        map.put("handbook_img/seed_cert_2.jpg", renderCredentialOrArticleJpeg(
                "CERT", "全国大学英语六级考试（CET-6）成绩报告单", "考生姓名：王明远  ·  学校：山东政法学院（法学院）",
                "总分：562 分（听力 196 / 阅读 204 / 写作与翻译 162） · 教育部教育考试院",
                new Color(30, 58, 138)));
        map.put("handbook_img/seed_cert_3.jpg", renderCredentialOrArticleJpeg(
                "CERT", "全国计算机等级考试（NCRE）二级合格证书", "持证人：周怀瑾  ·  科目：MS Office 高级应用与设计",
                "成绩等级：优秀  ·  证书编号：3726093024118  ·  教育部教育考试院",
                new Color(15, 118, 110)));

        map.put("handbook_img/seed_work_1.jpg", renderCredentialOrArticleJpeg(
                "ARTICLE", "原创普法推文《民法典视域下社区老年人防诈权益保护》",
                "发表平台：“青年山政”官方微信公众号  ·  作者：2024级法学1班 王明远",
                "正文 2,460 字 · 累计阅读 3,840 次 · 点赞 286 · 在看 142 · 获评月度十佳普法原创",
                new Color(109, 40, 217)));
        map.put("handbook_img/seed_work_2.jpg", renderCredentialOrArticleJpeg(
                "ARTICLE", "基层调研报告《街道人民调解在物业合同纠纷化解中的实证研究》",
                "发表刊物：民商法学院《民商法青年学刊》2026年第3期  ·  作者：周怀瑾",
                "全文 4,200 字 · 基于历下区文化东路司法所 26 起调解案例跟踪撰写",
                new Color(190, 24, 93)));

        return map;
    }

    private void uploadMissingAssetsToMinio(Map<String, byte[]> assets) {
        int uploaded = 0;
        for (Map.Entry<String, byte[]> entry : assets.entrySet()) {
            String key = entry.getKey();
            byte[] bytes = entry.getValue();
            // 始终覆盖刷新种子资源，确保升级后的高仿真证书/智慧树截图与多格式课件立即生效
            String contentType = guessContentType(key);
            minioFileService.uploadBytes(bytes, key, contentType);
            uploaded++;
        }
        log.info("Synced {} full-scenario showcase media & courseware objects to MinIO bucket labor-files.", uploaded);
    }

    private void exportPhysicalDemoAssetPack(Map<String, byte[]> assets) throws IOException {
        // 定位工作区根目录（兼容从工作区根目录或 backend/ 子目录启动）
        Path cwd = Path.of("").toAbsolutePath().normalize();
        Path workspaceRoot = cwd.getFileName() != null && "backend".equalsIgnoreCase(cwd.getFileName().toString())
                ? cwd.getParent()
                : cwd;
        Path packRoot = workspaceRoot.resolve("演示素材包");

        Path dir01 = Files.createDirectories(packRoot.resolve("01_教务批量导入Excel"));
        Path dir02 = Files.createDirectories(packRoot.resolve("02_课程学习资源课件包"));
        Path dir03 = Files.createDirectories(packRoot.resolve("03_实践活动发布与学生报名附件"));
        Path dir04 = Files.createDirectories(packRoot.resolve("04_学生平时实践记录实拍图集_含EXIF测试"));
        Path dir05 = Files.createDirectories(packRoot.resolve("05_评价手册四步素材与个人增值证书"));

        // 01: FastExcel 标准可导入学生表与教师多班级绑定表
        writeStudentImportDemoXlsx(dir01.resolve("01_山东政法学院_学生账号批量导入实测样表.xlsx"));
        writeTeacherBindDemoXlsx(dir01.resolve("02_山东政法学院_教师多班级授课绑定导入样表.xlsx"));

        // 02: 教学课件（PDF + DOCX + PPTX）
        Files.write(dir02.resolve("01_山东政法学院大学生劳动教育课程教学大纲_2026版.pdf"),
                assets.get("courseware/sdupsl_labor_syllabus_2026.pdf"));
        Files.write(dir02.resolve("02_劳动修养评价手册填写规范与优秀案例导学.pdf"),
                assets.get("courseware/seed_labor_guide.pdf"));
        Files.write(dir02.resolve("03_劳动修养评价手册高分撰写规范与范文选编.docx"),
                assets.get("courseware/handbook_high_score_guide.docx"));
        Files.write(dir02.resolve("04_新时代政法学子劳动精神与基层法治实践课件.pptx"),
                assets.get("courseware/grassroots_legal_practice_slides.pptx"));

        // 03: 活动报名附件
        Files.write(dir03.resolve("01_王明远_社区民法典普法志愿服务报名申请表.pdf"),
                assets.get("signup_att/apply_wangmingyuan_pufa.pdf"));
        Files.write(dir03.resolve("02_林知夏_社区民法典普法志愿服务报名申请表.pdf"),
                assets.get("signup_att/apply_linzhixia_pufa.pdf"));
        Files.write(dir03.resolve("03_周怀瑾_图书馆法学古籍整理志愿行动承诺书.pdf"),
                assets.get("signup_att/apply_zhouhuaijin_library.pdf"));

        // 04: 12 张三类劳动实拍照片 + 1 张嵌入真实 EXIF Orientation=6 (90°旋转) 的手机竖拍测试图
        Files.write(dir04.resolve("日常劳动_01_明德楼公共自习区整理.jpg"), assets.get("handbook_img/seed_daily_1.jpg"));
        Files.write(dir04.resolve("日常劳动_02_文明宿舍书架收纳与清扫.jpg"), assets.get("handbook_img/seed_daily_2.jpg"));
        Files.write(dir04.resolve("日常劳动_03_鼎山广场落叶清扫与碑廊养护.jpg"), assets.get("practice_img/demo_daily_3.jpg"));
        Files.write(dir04.resolve("日常劳动_04_第一餐厅后厨体验与光盘督导.jpg"), assets.get("practice_img/demo_daily_4.jpg"));
        Files.write(dir04.resolve("服务劳动_01_茂岭山社区民法典反诈咨询台.jpg"), assets.get("handbook_img/seed_service_1.jpg"));
        Files.write(dir04.resolve("服务劳动_02_社区高龄老人智能手机反诈辅导.jpg"), assets.get("handbook_img/seed_service_2.jpg"));
        Files.write(dir04.resolve("服务劳动_03_校图书馆法学古籍编目核校.jpg"), assets.get("practice_img/demo_service_3.jpg"));
        Files.write(dir04.resolve("服务劳动_04_济南特教中心宪法护苗公益课堂.jpg"), assets.get("practice_img/demo_service_4.jpg"));
        Files.write(dir04.resolve("专业劳动_01_历下区法律援助中心卷宗装订归档.jpg"), assets.get("handbook_img/seed_pro_1.jpg"));
        Files.write(dir04.resolve("专业劳动_02_法律援助接待窗口农民工维权笔录.jpg"), assets.get("handbook_img/seed_pro_2.jpg"));
        Files.write(dir04.resolve("专业劳动_03_街道司法所物业纠纷诉前人民调解.jpg"), assets.get("practice_img/demo_pro_3.jpg"));
        Files.write(dir04.resolve("专业劳动_04_法学实验中心大模拟法庭书记员实训.jpg"), assets.get("practice_img/demo_pro_4.jpg"));
        Files.write(dir04.resolve("EXIF自动正姿实测_手机竖拍带Orientation6旋转元数据.jpg"), buildExifOrientation6TestJpeg());

        // 05: 智慧树进度截图 + 荣誉证书 + 资格证书 + 作品发表截图
        Files.write(dir05.resolve("智慧树满分学习进度截图_王明远_2024010101.jpg"), assets.get("handbook_img/seed_theory_progress.jpg"));
        Files.write(dir05.resolve("智慧树满分学习进度截图_周怀瑾_2024020101.jpg"), assets.get("handbook_img/seed_theory_zhouhuaijin.jpg"));
        Files.write(dir05.resolve("荣誉奖项_01_山东政法学院鼎山特奖荣誉证书.jpg"), assets.get("handbook_img/seed_honor_1.jpg"));
        Files.write(dir05.resolve("荣誉奖项_02_明德杯模拟法庭辩论赛获奖证书.jpg"), assets.get("handbook_img/seed_honor_2.jpg"));
        Files.write(dir05.resolve("荣誉奖项_03_暑期三下乡社会实践先进个人证书.jpg"), assets.get("handbook_img/seed_honor_3.jpg"));
        Files.write(dir05.resolve("资格证书_01_国家普通话二级甲等证书扫描件.jpg"), assets.get("handbook_img/seed_cert_1.jpg"));
        Files.write(dir05.resolve("资格证书_02_全国大学英语六级562分成绩单.jpg"), assets.get("handbook_img/seed_cert_2.jpg"));
        Files.write(dir05.resolve("资格证书_03_全国计算机二级MSOffice优秀证书.jpg"), assets.get("handbook_img/seed_cert_3.jpg"));
        Files.write(dir05.resolve("作品论文_01_青年山政官微原创普法推文截图.jpg"), assets.get("handbook_img/seed_work_1.jpg"));
        Files.write(dir05.resolve("作品论文_02_民商法青年学刊人民调解调研论文截图.jpg"), assets.get("handbook_img/seed_work_2.jpg"));

        log.info("Exported physical demonstration asset pack to: {}", packRoot);
    }

    // =========================================================================
    // FastExcel 批量导入样表生成
    // =========================================================================

    private void writeStudentImportDemoXlsx(Path outFile) {
        List<StudentExcelRow> rows = List.of(
                new StudentExcelRow("2024010103", "沈清晏", "法学院", "法学", "2024级法学1班", "2024", "2028-07-01", "15605310103"),
                new StudentExcelRow("2024010104", "顾言蹊", "法学院", "法学", "2024级法学1班", "2024", "2028-07-01", "15605310104"),
                new StudentExcelRow("2024010203", "许知微", "法学院", "法学", "2024级法学2班", "2024", "2028-07-01", "15605310203"),
                new StudentExcelRow("2024010204", "唐景曜", "法学院", "法学", "2024级法学2班", "2024", "2028-07-01", "15605310204"),
                new StudentExcelRow("2024020103", "江逾白", "民商法学院", "民商法学", "2024级民商法1班", "2024", "2028-07-01", "15605310303"),
                new StudentExcelRow("2024020104", "温书意", "民商法学院", "民商法学", "2024级民商法1班", "2024", "2028-07-01", "15605310304")
        );
        FastExcel.write(outFile.toFile(), StudentExcelRow.class)
                .sheet("学生批量导入名单")
                .doWrite(rows);
    }

    private void writeTeacherBindDemoXlsx(Path outFile) {
        List<TeacherBindExcelRow> rows = List.of(
                new TeacherBindExcelRow("T2026001", "张老师", "法学院", "13805310001", "2026-2027-1", "2024级法学1班,2024级法学2班"),
                new TeacherBindExcelRow("T2026002", "李老师", "民商法学院", "13805310002", "2026-2027-1", "2024级民商法1班"),
                new TeacherBindExcelRow("T2026003", "王立群", "法学院", "13805310003", "2026-2027-1", "2024级法学2班")
        );
        FastExcel.write(outFile.toFile(), TeacherBindExcelRow.class)
                .sheet("教师多班级授课绑定")
                .doWrite(rows);
    }

    // =========================================================================
    // Apache POI Word (.docx) & PowerPoint (.pptx) 真实课件生成
    // =========================================================================

    private byte[] buildHighScoreGuideDocx() throws IOException {
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            XWPFParagraph title = doc.createParagraph();
            title.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun tr = title.createRun();
            tr.setText("山东政法学院《劳动修养评价手册》高分撰写规范与实务指引");
            tr.setBold(true);
            tr.setFontFamily("黑体");
            tr.setFontSize(18);

            XWPFParagraph sub = doc.createParagraph();
            sub.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun sr = sub.createRun();
            sr.setText("劳动教育教研室 编印  ·  2026—2027学年");
            sr.setColor("475569");
            sr.setFontSize(11);

            String[][] sections = {
                    {"一、理论学习评价（权重 30 分）撰写要点",
                            "1. 视频学习截图必须包含智慧树平台顶部或侧栏的本人真实姓名、学号及 100% 完成度标识，切勿裁剪掉个人信息。\n" +
                            "2. 理论心得不少于 200 纯文字，建议结合马克思主义劳动观、新时代法治人才职业伦理展开，避免空泛口号。"},
                    {"二、日常劳动与服务劳动（各 10 分）图文规范",
                            "1. 日常劳动聚焦宿舍内务、校园公共空间维护、食堂帮厨、生活手工技能；服务劳动聚焦社区普法、图书馆古籍整理、公益助老助残。\n" +
                            "2. 文字阐述均不少于 200 字，配 1~5 张本人出镜或第一视角现场实拍照片（严禁网络网图或非图片文件）。"},
                    {"三、专业劳动——《我的实习故事》（权重 30 分）核心标准",
                            "1. 必须自拟富有感染力的实务题目（如《卷宗里的民生温度——我在法律援助中心的实习故事》），平台导出 Word 时自动锁定为黑体四号加粗居中。\n" +
                            "2. 正文纯文字严格不少于 1500 字，全面使用中文全角标点符号（，。；：？！“”‘’（）），若从外部复制含英文半角标点，可使用工作台右上角【规范为中文全角标点】一键修复。\n" +
                            "3. 建议按“初入岗位的挑战 → 关键案例或卷宗细节 → 法理与民生的共情 → 成长反思”四段式展开，并将 1~5 张现场照片穿插锚定在对应段落下方。"},
                    {"四、个人增值评价（权重 20 分，三类合计上限 10 项）",
                            "系统自动生成 4 列合并格式的《个人增值评价明细表》，包含荣誉奖项类、资格证书类、作品论文类三大模块。每申报 1 项均须上传 1~3 张清晰证书扫描件或发表作品截图。"}
            };

            for (String[] sec : sections) {
                XWPFParagraph hp = doc.createParagraph();
                hp.setSpacingBefore(220);
                XWPFRun hr = hp.createRun();
                hr.setText(sec[0]);
                hr.setBold(true);
                hr.setFontFamily("黑体");
                hr.setFontSize(13);
                hr.setColor("163A70");

                for (String line : sec[1].split("\n")) {
                    XWPFParagraph bp = doc.createParagraph();
                    bp.setFirstLineIndent(480);
                    XWPFRun br = bp.createRun();
                    br.setText(line);
                    br.setFontFamily("宋体");
                    br.setFontSize(11);
                }
            }
            doc.write(out);
            return out.toByteArray();
        }
    }

    private byte[] buildLegalPracticeSlidesPptx() throws IOException {
        try (XMLSlideShow ppt = new XMLSlideShow(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ppt.setPageSize(new Dimension(960, 540));

            String[][] slidesData = {
                    {"新时代政法学子劳动精神与基层法治实践",
                            "山东政法学院 · 大学生劳动教育专题导学课件",
                            "• 崇法尚德 · 知行合一：从课堂法条走向基层社会治理现场\n• 课程体系：理论研学(30%) + 三维劳动实践(50%) + 个人增值成长(20%)\n• 档案护航：本科四年 + 毕业三年全周期数字化劳动成长档案"},
                    {"第一讲：日常劳动与服务劳动的修养价值",
                            "于方寸一屋涵养自律，于社区街巷传递法治微光",
                            "• 日常劳动：文明宿舍整理、校园书库维护、后厨食育体验，锤炼耐心与秩序感\n• 服务劳动：深入茂岭山等周边社区开展民法典防诈普法、银龄助老与特教护苗\n• 纪实方法：善用平台【平时实践记录】分阶段追加图文，随时积累一手鲜活素材"},
                    {"第二讲：专业劳动——如何写好《我的实习故事》",
                            "在法律援助窗口、人民调解室与法院庭审中体悟职业尊严",
                            "• 真实细节胜过宏大叙事：记录一次卷宗装订核查、一份农民工讨薪笔录或一场调解\n• 硬性规范：纯文字 >= 1500 字、规范全角中文标点、1~5 幅现场实拍段落混排\n• 联动闭环：讨论组优质图文帖 → 一键同步平时记录 → 一键导入评价手册"},
                    {"第三讲：五维考核评价与年度劳动成长画像",
                            "每一滴汗水与每一段思考，都将沉淀为你的山政专属勋章",
                            "• 教师分屏实时评阅：五维滑块精准赋分 + 个性化师评寄语回填定版 Word 总表\n• 全息年度成长回顾：12 个月活跃脉搏、班级基准双雷达、8 枚全校稀有度荣誉勋章\n• 毕业三年长效存证：助力政法学子求职选调、升学深造与个人修养全面发展"}
            };

            for (int i = 0; i < slidesData.length; i++) {
                XSLFSlide slide = ppt.createSlide();

                XSLFAutoShape bg = slide.createAutoShape();
                bg.setShapeType(ShapeType.RECT);
                bg.setAnchor(new Rectangle(0, 0, 960, 540));
                bg.setFillColor(i == 0 ? new Color(13, 27, 51) : new Color(246, 248, 252));

                XSLFAutoShape topBar = slide.createAutoShape();
                topBar.setShapeType(ShapeType.RECT);
                topBar.setAnchor(new Rectangle(0, 0, 960, i == 0 ? 14 : 86));
                topBar.setFillColor(i == 0 ? new Color(212, 168, 83) : new Color(22, 58, 112));

                XSLFTextBox titleBox = slide.createTextBox();
                titleBox.setAnchor(new Rectangle(54, i == 0 ? 110 : 18, 852, 70));
                XSLFTextParagraph tp = titleBox.addNewTextParagraph();
                XSLFTextRun tr = tp.addNewTextRun();
                tr.setText(slidesData[i][0]);
                tr.setFontFamily("Microsoft YaHei");
                tr.setFontSize(i == 0 ? 32.0 : 24.0);
                tr.setBold(true);
                tr.setFontColor(Color.WHITE);

                XSLFTextBox subBox = slide.createTextBox();
                subBox.setAnchor(new Rectangle(54, i == 0 ? 196 : 112, 852, 48));
                XSLFTextParagraph sp = subBox.addNewTextParagraph();
                XSLFTextRun sr = sp.addNewTextRun();
                sr.setText(slidesData[i][1]);
                sr.setFontFamily("Microsoft YaHei");
                sr.setFontSize(18.0);
                sr.setBold(true);
                sr.setFontColor(i == 0 ? new Color(243, 206, 122) : new Color(22, 58, 112));

                XSLFAutoShape card = slide.createAutoShape();
                card.setShapeType(ShapeType.ROUND_RECT);
                card.setAnchor(new Rectangle(54, i == 0 ? 268 : 176, 852, i == 0 ? 206 : 300));
                card.setFillColor(i == 0 ? new Color(22, 43, 80) : Color.WHITE);
                card.setLineColor(i == 0 ? new Color(212, 168, 83) : new Color(203, 213, 225));

                XSLFTextBox bodyBox = slide.createTextBox();
                bodyBox.setAnchor(new Rectangle(82, i == 0 ? 290 : 204, 796, 240));
                for (String bullet : slidesData[i][2].split("\n")) {
                    XSLFTextParagraph bp = bodyBox.addNewTextParagraph();
                    bp.setSpaceAfter(14.0);
                    XSLFTextRun br = bp.addNewTextRun();
                    br.setText(bullet);
                    br.setFontFamily("Microsoft YaHei");
                    br.setFontSize(17.5);
                    br.setFontColor(i == 0 ? new Color(226, 232, 240) : new Color(30, 41, 59));
                }
            }
            ppt.write(out);
            return out.toByteArray();
        }
    }

    // =========================================================================
    // PDF 课件与报名申请表生成
    // =========================================================================

    private byte[] buildHandbookGuidePdf() throws IOException {
        byte[] page1 = renderGuidePageJpeg(
                "山东政法学院《劳动修养评价手册》填写规范导学（第 1 页）",
                "一、课程考核总分构成（满分 100 分）",
                new String[]{
                        "1. 理论学习评价（30 分）：完成“智慧树”劳动教育视频学习，上传含本人姓名与学号的进度截图，撰写 >= 200 字心得感悟。",
                        "2. 日常劳动评价（10 分）：记录宿舍整理、校园卫生或生活技能实践，文字阐述 >= 200 字，配 1~5 张实拍照片。",
                        "3. 服务劳动评价（10 分）：记录社区普法、图书整理或公益志愿服务，文字阐述 >= 200 字，配 1~5 张实拍照片。",
                        "4. 专业劳动——我的实习故事（30 分）：自拟题目，正文纯文字 >= 1500 字，须使用规范中文全角标点，配 1~5 张实拍照片。",
                        "5. 个人增值评价（20 分）：涵盖荣誉奖项类、资格证书类、作品论文类，三类合计上限为 10 项，每项附 1~3 张证明扫描件。",
                        "",
                        "二、标准 Word (.docx) 导出硬性排版锁定参数",
                        "• 专业劳动自拟题目：黑体、四号（14pt）、加粗、居中、纯黑色。",
                        "• 正文阐述段落：宋体、小四（12pt）、纯黑色、1.5 倍行距、首行缩进 2 字符、段前段后 0 磅。",
                        "• 平台自动剔除原模板红色“以上内容仅供参考”提示文字，学生无需手动调整 Word 复杂格式。"
                },
                new Color(15, 44, 89)
        );
        byte[] page2 = renderGuidePageJpeg(
                "山东政法学院《劳动修养评价手册》优秀案例与操作指引（第 2 页）",
                "三、推荐填报闭环操作路径",
                new String[]{
                        "1. 平时动态随手记：参与活动后在【平时实践记录】拍照上传（前端自动正姿与压缩），支持分阶段多次追加随笔。",
                        "2. 讨论组一键同步：在【心得互动社区】发表图文心得获赞与教师红章点评后，可一键同步生成平时实践记录。",
                        "3. 评价手册一键导入：进入【劳动评价手册】点击【从实践记录导入】，自由勾选 1~5 张精选实拍照片。",
                        "4. 标点规范一键修复：在专业劳动编辑器点击【规范为中文全角标点】，自动转换英文半角标点且保护 1.5、10:30 等数字。",
                        "5. 正式提交与标准归档：提交后由任课教师分屏实时评分，评分完成后导出 .docx 自动在末页生成《课程考核成绩评定总表》。",
                        "",
                        "四、个人增值材料整理建议（三类总和 <= 10 项）",
                        "• 荣誉奖项类：奖学金（如鼎山特奖）、社会实践先进个人、模拟法庭学科竞赛获奖证书扫描件。",
                        "• 资格证书类：普通话等级证书、英语四六级成绩单、计算机等级证书、机动车驾驶证等。",
                        "• 作品论文类：公开发表学术论文、青年山政公众号原创普法推文、法律调研报告截图。"
                },
                new Color(30, 64, 175)
        );
        return wrapJpegsAsA4Pdf(List.of(page1, page2), 1190, 1684);
    }

    private byte[] buildSyllabusPdf() throws IOException {
        byte[] page1 = renderGuidePageJpeg(
                "山东政法学院《大学生劳动教育》课程教学大纲（2026 修订版）",
                "一、课程定位与培养目标",
                new String[]{
                        "《大学生劳动教育》是面向全校本科生开设的必修通识与实践融合课程。课程紧扣山东政法学院“崇法尚德、致公重民”办学特色，将日常生活劳动、公益服务劳动与法学政法专业实务劳动深度贯通。",
                        "1. 价值塑造：引导学生树立马克思主义劳动价值观，养成尊重普通劳动者、珍惜劳动成果的道德品质。",
                        "2. 能力养成：锤炼独立生活打理能力、基层群众普法沟通能力以及法律援助、人民调解、卷宗归档等专业实务技能。",
                        "3. 数字存证：依托全校统一的数字化劳动档案平台，建立“在校四年活跃培养 + 毕业三年封存调阅”全周期成长记录。",
                        "",
                        "二、学期实践学时与模块分布要求",
                        "• 理论研学模块（8 学时）：依托智慧树平台及校内导学课件完成专题学习与理论反思。",
                        "• 日常与服务劳动模块（8 学时）：每学期至少完整深度记录 1 次日常劳动与 1 次公益服务劳动。",
                        "• 专业劳动见习模块（16 学时）：结合法院、检察院、司法所、法律援助中心、模拟法庭等场景完成深度实务历练。"
                },
                new Color(19, 78, 74)
        );
        return wrapJpegsAsA4Pdf(List.of(page1), 1190, 1684);
    }

    private byte[] buildSignupApplicationPdf(String docTitle, String eventTitle, String stuName,
                                             String stuNo, String classInfo, String phone, String statement)
            throws IOException {
        byte[] page = renderGuidePageJpeg(
                docTitle,
                "一、报名活动与申请人基本信息",
                new String[]{
                        "• 申报实践活动名称：" + eventTitle,
                        "• 申请人姓名：" + stuName + "        • 学号：" + stuNo,
                        "• 所属学院与班级：" + classInfo,
                        "• 联系电话：" + phone + "        • 申请状态：本人实名在线提交",
                        "",
                        "二、个人特长说明与实践承诺",
                        statement,
                        "本人承诺在实践活动期间服从带队教师与接收单位安排，严格遵守安全纪律与法律职业伦理规范，认真完成各项劳动任务并如实提交图文实践总结。"
                },
                new Color(22, 58, 112)
        );
        return wrapJpegsAsA4Pdf(List.of(page), 1190, 1684);
    }

    // =========================================================================
    // 4 种高辨识度仿真视觉图片渲染器
    // =========================================================================

    /**
     * 样式 1：智慧树在线课程学习进度 100% 实名网页界面仿真截图
     */
    private byte[] renderZhihuishuProgressJpeg(String realName, String stuNo, String deptClass, String examScore)
            throws IOException {
        int w = 1200;
        int h = 760;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        enableQuality(g);

        g.setColor(new Color(241, 245, 249));
        g.fillRect(0, 0, w, h);

        // 顶部仿真浏览器栏与智慧树绿色导航头
        g.setColor(new Color(15, 23, 42));
        g.fillRect(0, 0, w, 46);
        g.setColor(new Color(239, 68, 68));
        g.fillOval(20, 16, 13, 13);
        g.setColor(new Color(245, 158, 11));
        g.fillOval(40, 16, 13, 13);
        g.setColor(new Color(34, 197, 94));
        g.fillOval(60, 16, 13, 13);
        g.setColor(new Color(148, 163, 184));
        g.setFont(pickCjkFont(Font.PLAIN, 15));
        g.drawString("https://studyh5.zhihuishu.com/learning/sdupsl-labor-education-2026", 102, 28);

        g.setPaint(new GradientPaint(0, 46, new Color(13, 148, 136), w, 128, new Color(37, 99, 235)));
        g.fillRect(0, 46, w, 86);
        g.setColor(Color.WHITE);
        g.setFont(pickCjkFont(Font.BOLD, 26));
        g.drawString("智慧树 · 山东政法学院《新时代大学生劳动教育与法治修养》在线学习中心", 38, 98);

        // 左侧学生实名认证档案卡 + 100% 进度环
        g.setColor(Color.WHITE);
        g.fillRoundRect(36, 156, 390, 566, 20, 20);
        g.setColor(new Color(226, 232, 240));
        g.drawRoundRect(36, 156, 390, 566, 20, 20);

        g.setColor(new Color(15, 23, 42));
        g.setFont(pickCjkFont(Font.BOLD, 23));
        g.drawString("实名学习档案信息", 64, 202);

        g.setFont(pickCjkFont(Font.BOLD, 21));
        g.setColor(new Color(30, 64, 175));
        g.drawString("姓名：" + realName, 64, 246);
        g.drawString("学号：" + stuNo, 64, 282);
        g.setFont(pickCjkFont(Font.PLAIN, 18));
        g.setColor(new Color(71, 85, 105));
        g.drawString("院系：" + deptClass, 64, 316);

        // 100% 绿色圆环
        g.setStroke(new BasicStroke(16f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(220, 252, 231));
        g.drawOval(138, 356, 186, 186);
        g.setColor(new Color(16, 185, 129));
        g.drawArc(138, 356, 186, 186, 90, -360);
        g.setStroke(new BasicStroke(1f));

        g.setColor(new Color(5, 150, 105));
        g.setFont(pickCjkFont(Font.BOLD, 44));
        g.drawString("100%", 170, 456);
        g.setFont(pickCjkFont(Font.BOLD, 17));
        g.drawString("视频已完成", 186, 488);

        g.setColor(new Color(236, 253, 245));
        g.fillRoundRect(64, 576, 334, 112, 14, 14);
        g.setColor(new Color(4, 120, 87));
        g.setFont(pickCjkFont(Font.BOLD, 19));
        g.drawString("✓ 课程视频总进度：100% (16/16讲)", 82, 616);
        g.drawString("✓ 期末线上考核成绩：" + examScore + " 分（合格）", 82, 656);

        // 右侧章节完成列表
        g.setColor(Color.WHITE);
        g.fillRoundRect(452, 156, 712, 566, 20, 20);
        g.setColor(new Color(15, 23, 42));
        g.setFont(pickCjkFont(Font.BOLD, 23));
        g.drawString("章节视频观看与测验完成明细", 484, 202);

        String[] chapters = {
                "第一章  马克思主义劳动价值观与人的全面发展（3讲）",
                "第二章  中华优秀传统耕读文化与新时代工匠精神（3讲）",
                "第三章  日常生活劳动美学、宿舍共同体与自律养成（2讲）",
                "第四章  公益服务劳动、社区治理与青年普法责任（3讲）",
                "第五章  法学专业劳动伦理、法律援助与人民调解实务（3讲）",
                "第六章  数字时代新型劳动形态与劳动者合法权益保障（2讲）"
        };

        int cy = 242;
        for (String ch : chapters) {
            g.setColor(new Color(248, 250, 252));
            g.fillRoundRect(484, cy, 648, 66, 12, 12);
            g.setColor(new Color(226, 232, 240));
            g.drawRoundRect(484, cy, 648, 66, 12, 12);

            g.setColor(new Color(30, 41, 59));
            g.setFont(pickCjkFont(Font.BOLD, 18));
            g.drawString(ch, 504, cy + 40);

            g.setColor(new Color(22, 163, 74));
            g.fillRoundRect(1002, cy + 17, 112, 32, 16, 16);
            g.setColor(Color.WHITE);
            g.setFont(pickCjkFont(Font.BOLD, 15));
            g.drawString("✓ 100% 完成", 1014, cy + 39);
            cy += 78;
        }

        g.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", baos);
        return baos.toByteArray();
    }

    /**
     * 样式 2：现场实践纪实插画摄影画面（带取景框、时间戳水印与不同几何场景插画）
     */
    private byte[] renderFieldPhotoJpeg(String categoryTag, String title, String timeLocation,
                                        String fieldNote, Color c1, Color c2, int variant) throws IOException {
        int w = 1280;
        int h = 840;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        enableQuality(g);

        g.setPaint(new GradientPaint(0, 0, c1, w, h, c2));
        g.fillRect(0, 0, w, h);

        // 根据 variant 绘制不同艺术化建筑/书架/社区/法庭背景剪影，让每张照片视觉构图截然不同
        g.setColor(new Color(255, 255, 255, 34));
        if (variant % 4 == 1) {
            // 教学楼/书架阵列构图
            for (int i = 0; i < 6; i++) {
                g.fillRoundRect(90 + i * 190, 140 + (i % 2) * 35, 145, 420, 16, 16);
            }
        } else if (variant % 4 == 2) {
            // 阳光光晕与社区拱门构图
            g.fillOval(820, -60, 420, 420);
            g.fillArc(180, 200, 920, 740, 0, 180);
        } else if (variant % 4 == 3) {
            // 远山与旗帜天际线构图
            int[] xs = {0, 340, 620, 920, 1280, 1280, 0};
            int[] ys = {560, 250, 430, 210, 490, 840, 840};
            g.fillPolygon(xs, ys, xs.length);
            g.setColor(new Color(253, 224, 71, 80));
            g.fillOval(940, 100, 130, 130);
        } else {
            // 法庭徽章对称柱廊构图
            g.fillRect(140, 110, 1000, 32);
            for (int i = 0; i < 5; i++) {
                g.fillRect(190 + i * 215, 150, 48, 390);
            }
        }

        // 相机取景器四角准星与顶部 REC 纪实水印
        g.setStroke(new BasicStroke(3f));
        g.setColor(new Color(255, 255, 255, 150));
        g.drawLine(46, 46, 96, 46);
        g.drawLine(46, 46, 46, 96);
        g.drawLine(w - 46, 46, w - 96, 46);
        g.drawLine(w - 46, 46, w - 46, 96);
        g.drawLine(46, h - 46, 96, h - 46);
        g.drawLine(46, h - 46, 46, h - 96);
        g.drawLine(w - 46, h - 46, w - 96, h - 46);
        g.drawLine(w - 46, h - 46, w - 46, h - 96);

        g.setColor(new Color(15, 23, 42, 165));
        g.fillRoundRect(76, 66, 360, 46, 23, 23);
        g.setColor(new Color(74, 222, 128));
        g.fillOval(96, 82, 14, 14);
        g.setColor(Color.WHITE);
        g.setFont(pickCjkFont(Font.BOLD, 19));
        g.drawString(categoryTag, 122, 96);

        // 底部半透明毛玻璃现场纪实信息铭牌
        g.setColor(new Color(9, 14, 28, 212));
        g.fill(new RoundRectangle2D.Double(72, 500, w - 144, 268, 26, 26));
        g.setColor(new Color(255, 255, 255, 65));
        g.drawRoundRect(72, 500, w - 144, 268, 26, 26);

        g.setColor(new Color(253, 224, 71));
        g.setFont(pickCjkFont(Font.BOLD, 20));
        g.drawString("📍 " + timeLocation, 110, 552);

        g.setColor(Color.WHITE);
        g.setFont(pickCjkFont(Font.BOLD, 36));
        drawWrappedLine(g, title, 110, 612, w - 220, 48);

        g.setColor(new Color(203, 213, 225));
        g.setFont(pickCjkFont(Font.PLAIN, 22));
        drawWrappedLine(g, "现场纪实：" + fieldNote, 110, 692, w - 220, 34);

        g.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", baos);
        return baos.toByteArray();
    }

    /**
     * 样式 3：烫金双框红章荣誉获奖证书扫描件
     */
    private byte[] renderHonorCertificateJpeg(String recipient, String classInfo, String citation,
                                              String issuer, String dateText) throws IOException {
        int w = 1200;
        int h = 840;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        enableQuality(g);

        // 象牙宣纸底色
        g.setColor(new Color(253, 250, 240));
        g.fillRect(0, 0, w, h);

        // 双层烫金花边外框
        g.setColor(new Color(180, 130, 46));
        g.setStroke(new BasicStroke(8f));
        g.drawRect(38, 38, w - 76, h - 76);
        g.setStroke(new BasicStroke(2.5f));
        g.drawRect(56, 56, w - 112, h - 112);

        // 绯红大标题
        g.setColor(new Color(185, 28, 28));
        g.setFont(pickCjkFont(Font.BOLD, 58));
        g.drawString("荣  誉  证  书", 395, 178);
        g.setColor(new Color(212, 168, 83));
        g.fillRect(360, 202, 480, 4);

        // 获奖人抬头
        g.setColor(new Color(15, 23, 42));
        g.setFont(pickCjkFont(Font.BOLD, 30));
        g.drawString(classInfo + "  " + recipient + "  同学：", 124, 294);

        // 颁奖词正文
        g.setFont(pickCjkFont(Font.PLAIN, 30));
        drawWrappedLine(g, "    " + citation + "特发此证，以资鼓励。", 124, 372, w - 248, 54);

        // 右下角颁发单位与半透明朱砂红公章
        g.setColor(new Color(30, 41, 59));
        g.setFont(pickCjkFont(Font.BOLD, 26));
        g.drawString(issuer, 720, 646);
        g.setFont(pickCjkFont(Font.PLAIN, 24));
        g.drawString(dateText, 760, 696);

        g.setColor(new Color(220, 38, 38, 155));
        g.setStroke(new BasicStroke(5f));
        g.drawOval(768, 538, 184, 184);
        g.setStroke(new BasicStroke(1.8f));
        g.drawOval(778, 548, 164, 164);
        g.setFont(pickCjkFont(Font.BOLD, 42));
        g.drawString("★", 839, 642);
        g.setFont(pickCjkFont(Font.BOLD, 17));
        g.drawString("山东政法学院荣誉印鉴", 784, 678);

        g.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", baos);
        return baos.toByteArray();
    }

    /**
     * 样式 4：资格等级证书或官方公众号/学术期刊作品发表截图
     */
    private byte[] renderCredentialOrArticleJpeg(String mode, String mainTitle, String holderLine,
                                                 String detailLine, Color themeColor) throws IOException {
        int w = 1160;
        int h = 760;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        enableQuality(g);

        g.setColor(new Color(244, 247, 252));
        g.fillRect(0, 0, w, h);

        g.setColor(Color.WHITE);
        g.fillRoundRect(56, 52, w - 112, h - 104, 24, 24);
        g.setColor(themeColor);
        g.fillRoundRect(56, 52, w - 112, 118, 24, 24);
        g.fillRect(56, 140, w - 112, 30);

        g.setColor(new Color(253, 230, 138));
        g.setFont(pickCjkFont(Font.BOLD, 19));
        g.drawString("ARTICLE".equals(mode) ? "ORIGINAL PUBLICATION · 学术与普法原创作品发表存证" : "OFFICIAL CREDENTIAL · 国家与行业资格等级证书核验件", 96, 98);

        g.setColor(Color.WHITE);
        g.setFont(pickCjkFont(Font.BOLD, 31));
        g.drawString(mainTitle, 96, 146);

        g.setColor(new Color(15, 23, 42));
        g.setFont(pickCjkFont(Font.BOLD, 26));
        drawWrappedLine(g, holderLine, 96, 254, w - 192, 42);

        g.setColor(new Color(248, 250, 252));
        g.fillRoundRect(96, 326, w - 192, 230, 16, 16);
        g.setColor(new Color(203, 213, 225));
        g.drawRoundRect(96, 326, w - 192, 230, 16, 16);

        g.setColor(themeColor);
        g.setFont(pickCjkFont(Font.BOLD, 24));
        drawWrappedLine(g, detailLine, 126, 396, w - 252, 44);

        g.setColor(new Color(100, 116, 139));
        g.setFont(pickCjkFont(Font.PLAIN, 20));
        g.drawString("✓ 已通过山东政法学院劳动修养评价平台个人增值模块实名核验存证", 126, 512);

        g.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", baos);
        return baos.toByteArray();
    }

    /**
     * 生成包含真实 TIFF/EXIF APP1 Orientation = 6（顺时针旋转 90°）元数据的测试 JPEG，
     * 供前端 <SmartImageUploader /> 实测“读取 EXIF 自动摆正 + Canvas 体积压缩”完整链路。
     */
    private byte[] buildExifOrientation6TestJpeg() throws IOException {
        byte[] rawJpg = renderFieldPhotoJpeg(
                "EXIF 自动正姿压缩实测图", "手机竖拍带 Orientation=6 旋转元数据测试样张",
                "上传至平台后将自动识别 EXIF 并摆正方向、无感压缩体积",
                "可在【个人档案中心 → 照片正姿与无损画质压缩检测】或任意上传框拖拽实测",
                new Color(30, 64, 175), new Color(16, 185, 129), 2);

        // 标准最小合法 EXIF APP1 段（Little-Endian 'II', 1 IFD entry: Tag 0x0112 Orientation = 6）
        byte[] exifPayload = new byte[]{
                'E', 'x', 'i', 'f', 0, 0,
                'I', 'I', 0x2A, 0x00, 0x08, 0x00, 0x00, 0x00,
                0x01, 0x00, // 1 IFD entry
                0x12, 0x01, // Tag 0x0112 (Orientation)
                0x03, 0x00, // Type SHORT (3)
                0x01, 0x00, 0x00, 0x00, // Count 1
                0x06, 0x00, 0x00, 0x00, // Value 6 (Rotate 90 CW)
                0x00, 0x00, 0x00, 0x00  // Next IFD offset 0
        };
        int segLen = exifPayload.length + 2;

        ByteArrayOutputStream out = new ByteArrayOutputStream(rawJpg.length + 64);
        // JPEG SOI (0xFF 0xD8)
        out.write(0xFF);
        out.write(0xD8);
        // APP1 Marker (0xFF 0xE1) + big-endian length + EXIF payload
        out.write(0xFF);
        out.write(0xE1);
        out.write((segLen >> 8) & 0xFF);
        out.write(segLen & 0xFF);
        out.write(exifPayload);
        // 原图剩余字节（跳过前2字节 SOI）
        out.write(rawJpg, 2, rawJpg.length - 2);
        return out.toByteArray();
    }

    private String guessContentType(String key) {
        if (key.endsWith(".pdf")) return "application/pdf";
        if (key.endsWith(".docx")) return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        if (key.endsWith(".pptx")) return "application/vnd.openxmlformats-officedocument.presentationml.presentation";
        return "image/jpeg";
    }

    private byte[] renderGuidePageJpeg(String pageTitle, String sectionHeading, String[] lines, Color accent)
            throws IOException {
        int w = 1190;
        int h = 1684;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        enableQuality(g);

        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w, h);

        g.setColor(accent);
        g.fillRect(0, 0, w, 176);
        g.setColor(new Color(253, 230, 138));
        g.setFont(pickCjkFont(Font.BOLD, 24));
        g.drawString("SHANDONG UNIVERSITY OF POLITICAL SCIENCE AND LAW · 山东政法学院劳动教育平台", 76, 66);
        g.setColor(Color.WHITE);
        g.setFont(pickCjkFont(Font.BOLD, 34));
        g.drawString(pageTitle, 76, 128);

        g.setColor(accent);
        g.setFont(pickCjkFont(Font.BOLD, 30));
        g.drawString(sectionHeading, 76, 256);
        g.setColor(new Color(203, 213, 225));
        g.fillRect(76, 274, w - 152, 3);

        g.setColor(new Color(30, 41, 59));
        g.setFont(pickCjkFont(Font.PLAIN, 26));
        int y = 342;
        for (String line : lines) {
            if (line.isEmpty()) {
                y += 30;
                continue;
            }
            if (line.startsWith("二、") || line.startsWith("四、")) {
                y += 12;
                g.setColor(accent);
                g.setFont(pickCjkFont(Font.BOLD, 30));
                g.drawString(line, 76, y);
                g.setColor(new Color(203, 213, 225));
                g.fillRect(76, y + 16, w - 152, 3);
                y += 66;
                g.setColor(new Color(30, 41, 59));
                g.setFont(pickCjkFont(Font.PLAIN, 26));
                continue;
            }
            y = drawWrappedLine(g, line, 76, y, w - 152, 44);
            y += 22;
        }

        g.setColor(new Color(148, 163, 184));
        g.fillRect(76, h - 108, w - 152, 2);
        g.setFont(pickCjkFont(Font.PLAIN, 20));
        g.drawString("山东政法学院劳动教育教研室 · 大学生劳动教育修养评价与实践管理平台", 76, h - 64);

        g.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", baos);
        return baos.toByteArray();
    }

    private byte[] wrapJpegsAsA4Pdf(List<byte[]> pageJpegs, int imgW, int imgH) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();
        out.write("%PDF-1.4\n%\u00E2\u00E3\u00CF\u00D3\n".getBytes(StandardCharsets.ISO_8859_1));

        int pageCount = pageJpegs.size();
        offsets.add(out.size());
        writeAscii(out, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < pageCount; i++) {
            int pageObjId = 3 + i * 3;
            kids.append(pageObjId).append(" 0 R ");
        }
        offsets.add(out.size());
        writeAscii(out, "2 0 obj\n<< /Type /Pages /Kids [ " + kids + "] /Count " + pageCount + " >>\nendobj\n");

        for (int i = 0; i < pageCount; i++) {
            int pageObjId = 3 + i * 3;
            int imgObjId = pageObjId + 1;
            int contentObjId = pageObjId + 2;
            byte[] jpg = pageJpegs.get(i);

            offsets.add(out.size());
            writeAscii(out, pageObjId + " 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
                    + "/Resources << /XObject << /Im0 " + imgObjId + " 0 R >> >> "
                    + "/Contents " + contentObjId + " 0 R >>\nendobj\n");

            offsets.add(out.size());
            writeAscii(out, imgObjId + " 0 obj\n<< /Type /XObject /Subtype /Image /Width " + imgW
                    + " /Height " + imgH + " /ColorSpace /DeviceRGB /BitsPerComponent 8 "
                    + "/Filter /DCTDecode /Length " + jpg.length + " >>\nstream\n");
            out.write(jpg);
            writeAscii(out, "\nendstream\nendobj\n");

            String contentStr = "q 595 0 0 842 0 0 cm /Im0 Do Q\n";
            byte[] contentBytes = contentStr.getBytes(StandardCharsets.ISO_8859_1);
            offsets.add(out.size());
            writeAscii(out, contentObjId + " 0 obj\n<< /Length " + contentBytes.length + " >>\nstream\n");
            out.write(contentBytes);
            writeAscii(out, "endstream\nendobj\n");
        }

        int xrefOffset = out.size();
        writeAscii(out, "xref\n0 " + (offsets.size() + 1) + "\n0000000000 65535 f \n");
        for (int off : offsets) {
            writeAscii(out, String.format("%010d 00000 n \n", off));
        }
        writeAscii(out, "trailer\n<< /Size " + (offsets.size() + 1) + " /Root 1 0 R >>\nstartxref\n"
                + xrefOffset + "\n%%EOF\n");
        return out.toByteArray();
    }

    private void writeAscii(ByteArrayOutputStream out, String s) throws IOException {
        out.write(s.getBytes(StandardCharsets.ISO_8859_1));
    }

    private void enableQuality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
    }

    private Font pickCjkFont(int style, int size) {
        for (String name : new String[]{
                "Microsoft YaHei", "SimHei", "PingFang SC",
                "WenQuanYi Zen Hei", "WenQuanYi Micro Hei", "Noto Sans CJK SC", "SansSerif"
        }) {
            Font f = new Font(name, style, size);
            if (f.canDisplay('山') && f.canDisplay('政')) {
                return f;
            }
        }
        return new Font(Font.SANS_SERIF, style, size);
    }

    private int drawWrappedLine(Graphics2D g, String text, int x, int y, int maxW, int lineH) {
        FontMetrics fm = g.getFontMetrics();
        StringBuilder cur = new StringBuilder();
        int curY = y;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (fm.stringWidth(cur.toString() + ch) > maxW && cur.length() > 0) {
                g.drawString(cur.toString(), x, curY);
                curY += lineH;
                cur.setLength(0);
            }
            cur.append(ch);
        }
        if (cur.length() > 0) {
            g.drawString(cur.toString(), x, curY);
        }
        return curY + lineH;
    }
}
