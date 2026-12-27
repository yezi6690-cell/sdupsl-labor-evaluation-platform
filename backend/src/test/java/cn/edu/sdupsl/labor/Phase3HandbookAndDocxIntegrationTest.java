package cn.edu.sdupsl.labor;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.dao.SaTokenDaoDefaultImpl;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.StatObjectResponse;
import okhttp3.Headers;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.imageio.ImageIO;
import javax.sql.DataSource;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:sdupsl_labor_m3_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE"
})
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class Phase3HandbookAndDocxIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DataSource dataSource;

    @MockBean
    private MinioClient minioClient;

    private static boolean schemaLoaded = false;
    private static final Map<String, byte[]> IN_MEMORY_MINIO = new ConcurrentHashMap<>();
    private static byte[] SAMPLE_PNG_BYTES;

    @BeforeEach
    void setUpM3TestEnv() throws Exception {
        if (!(SaManager.getSaTokenDao() instanceof SaTokenDaoDefaultImpl)) {
            SaManager.setSaTokenDao(new SaTokenDaoDefaultImpl());
        }
        if (SAMPLE_PNG_BYTES == null) {
            SAMPLE_PNG_BYTES = generateSamplePngBytes("default-seed");
        }
        if (!schemaLoaded) {
            executeSqlFileIntoH2("V1__init_foundation.sql");
            executeSqlFileIntoH2("V2__init_activities_and_logs.sql");
            executeSqlFileIntoH2("V3__init_handbook_and_value_added.sql");
            schemaLoaded = true;
        }
        wireInMemoryMinioMock();
    }

    private void wireInMemoryMinioMock() throws Exception {
        when(minioClient.putObject(any(PutObjectArgs.class))).thenAnswer(inv -> {
            PutObjectArgs args = inv.getArgument(0);
            byte[] bytes = args.stream().readAllBytes();
            IN_MEMORY_MINIO.put(args.object(), bytes);
            return null;
        });

        when(minioClient.statObject(any(StatObjectArgs.class))).thenAnswer(inv -> {
            StatObjectArgs args = inv.getArgument(0);
            if (IN_MEMORY_MINIO.containsKey(args.object())) {
                return mock(StatObjectResponse.class);
            }
            throw new RuntimeException("Object not found: " + args.object());
        });

        when(minioClient.getObject(any(GetObjectArgs.class))).thenAnswer(inv -> {
            GetObjectArgs args = inv.getArgument(0);
            byte[] data = IN_MEMORY_MINIO.get(args.object());
            if (data == null && (args.object().endsWith(".jpg") || args.object().endsWith(".png"))) {
                data = generateSamplePngBytes(args.object());
            }
            if (data == null) {
                throw new RuntimeException("Missing object: " + args.object());
            }
            return new GetObjectResponse(Headers.of(), args.bucket(), null, args.object(),
                    new ByteArrayInputStream(data));
        });
    }

    private byte[] generateSamplePngBytes(String keySeed) throws Exception {
        int h = keySeed != null ? keySeed.hashCode() : 42;
        BufferedImage img = new BufferedImage(480, 320, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(Math.abs(h * 31) % 200 + 20, Math.abs(h * 17) % 200 + 20, Math.abs(h * 13) % 200 + 20));
        g.fillRect(0, 0, 480, 320);
        g.setColor(Color.WHITE);
        g.fillRect(40, 40, 400, 240);
        g.setColor(Color.DARK_GRAY);
        g.drawString(keySeed != null ? keySeed : "sample", 60, 160);
        g.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return baos.toByteArray();
    }

    private void executeSqlFileIntoH2(String filename) throws Exception {
        Path sqlPath = Path.of(System.getProperty("user.dir")).resolve("../sql/" + filename).normalize();
        if (!Files.exists(sqlPath)) {
            sqlPath = Path.of(System.getProperty("user.dir")).resolve("sql/" + filename).normalize();
        }
        String rawSql = Files.readString(sqlPath, StandardCharsets.UTF_8);

        StringBuilder cleaned = new StringBuilder();
        for (String line : rawSql.split("\r?\n")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("--")) {
                continue;
            }
            String upper = trimmed.toUpperCase();
            if (upper.startsWith("SET NAMES")
                    || upper.startsWith("CREATE DATABASE")
                    || upper.startsWith("DEFAULT CHARACTER SET")
                    || upper.startsWith("COLLATE ")
                    || upper.startsWith("USE ")) {
                continue;
            }
            String h2Line = line
                    .replaceAll("(?i)ON UPDATE CURRENT_TIMESTAMP", "")
                    .replaceAll("(?i)ENGINE=InnoDB[^;]*", "")
                    .replaceAll("\\bJSON\\b", "LONGTEXT");
            if ("V2__init_activities_and_logs.sql".equals(filename)) {
                h2Line = h2Line.replace("`idx_class_sem`", "`idx_prac_log_class_sem`");
            }
            cleaned.append(h2Line).append("\n");
        }

        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            for (String statement : cleaned.toString().split(";")) {
                String sql = statement.trim();
                if (!sql.isEmpty()) {
                    stmt.execute(sql);
                }
            }
        }
    }

    private String loginBearer(String username, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("username", username, "password", password));
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString(StandardCharsets.UTF_8));
        return "Bearer " + root.path("data").path("tokenValue").asText();
    }

    @Test
    @Order(1)
    @DisplayName("测试1：验证平时记录一键载入、中文全角标点智能转换（保护1.5小数点）及全量提交规范校验与撤回")
    void shouldImportDailyLogNormalizePunctuationValidateAndSubmit() throws Exception {
        String stu2Token = loginBearer("2024020101", "Student@123");

        // 1. 从平时实践记录库(id=2)一键载入到服务劳动板块
        String importReq = """
                {
                  "logId": 2,
                  "targetSection": "SERVICE"
                }
                """;
        mockMvc.perform(post("/api/v1/student/handbooks/2026-2027-1/import-log")
                        .header("Authorization", stu2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(importReq))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.serviceSourceLogId").value(2))
                .andExpect(jsonPath("$.data.serviceTitle").value("社区老年智能手机防诈骗志愿辅导服务"));

        // 2. 验证中文全角标点智能转换（精准转换弯引号/全角冒号/全角逗号/感叹号，且保留 1.5 小数点！）
        String punctBody = objectMapper.writeValueAsString(
                Map.of("text", "\"实习收获\": 很大, 提升了1.5倍效率!")
        );
        mockMvc.perform(post("/api/v1/student/handbooks/normalize-punctuation")
                        .header("Authorization", stu2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(punctBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.normalizedText").value("“实习收获”：很大，提升了1.5倍效率！"))
                .andExpect(jsonPath("$.data.remainingIssues.length()").value(0));

        // 3. 个人增值评价超过 10 项（11 项）在草稿保存阶段即被强制拦截
        List<Map<String, Object>> elevenItems = new ArrayList<>();
        for (int i = 1; i <= 11; i++) {
            elevenItems.add(Map.of(
                    "category", "HONOR",
                    "itemTitle", "测试荣誉奖项第" + i + "项",
                    "proofImages", List.of("http://localhost:9000/labor-files/handbook_img/p.jpg")
            ));
        }
        Map<String, Object> overLimitDraft = new HashMap<>();
        overLimitDraft.put("valueAddedItems", elevenItems);
        mockMvc.perform(put("/api/v1/student/handbooks/2026-2027-1/draft")
                        .header("Authorization", stu2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(overLimitDraft)))
                .andExpect(status().isBadRequest());

        // 4. 保存包含多项违规的草稿（字数不足、6张超限照片、0张照片、残留英文直引号、含"以上内容仅供参考"）并尝试正式提交
        Map<String, Object> invalidDraft = new HashMap<>();
        invalidDraft.put("theoryFinished", 1);
        invalidDraft.put("theoryScreenshotUrl", "http://localhost:9000/labor-files/handbook_img/t.jpg");
        invalidDraft.put("theoryEssay", "字数不够并且残留了以上内容仅供参考。");
        invalidDraft.put("dailyEssay", "日常劳动字数不足。");
        invalidDraft.put("dailyImages", List.of("u1.jpg", "u2.jpg", "u3.jpg", "u4.jpg", "u5.jpg", "u6.jpg"));
        invalidDraft.put("serviceEssay", "服务劳动字数不足。");
        invalidDraft.put("serviceImages", List.of());
        invalidDraft.put("proStoryTitle", "我的实习故事");
        invalidDraft.put("proStoryEssay", "这里有英文直引号\"测试\"且字数远不足一千五百字。");
        invalidDraft.put("proImages", List.of());

        mockMvc.perform(put("/api/v1/student/handbooks/2026-2027-1/draft")
                        .header("Authorization", stu2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDraft)))
                .andExpect(status().isOk());

        MvcResult badSubmit = mockMvc.perform(post("/api/v1/student/handbooks/2026-2027-1/submit")
                        .header("Authorization", stu2Token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.data.violations.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(7)))
                .andReturn();
        String badBody = badSubmit.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(badBody).contains("以上内容仅供参考", "日常劳动佐证照片", "服务劳动佐证照片", "1500", "英文半角直引号");

        // 5. 修复全部内容达到硬性规范 -> 正式提交为 1-待批阅，随后成功撤回至 0-草稿
        String essay220 = "通过认真参与山东政法学院劳动教育理论与实践课程学习，我深刻认识到崇尚劳动与精益求精的时代价值。".repeat(6);
        String story1600 = "在历下区基层法治实践与社区民商法调解志愿服务过程中，我始终坚持严谨求实的专业劳动态度，认真完成每一次材料整理与当事人口述笔录核对。".repeat(26);

        Map<String, Object> validDraft = new HashMap<>();
        validDraft.put("theoryFinished", 1);
        validDraft.put("theoryScreenshotUrl", "http://localhost:9000/labor-files/handbook_img/t.jpg");
        validDraft.put("theoryEssay", essay220);
        validDraft.put("dailyTitle", "宿舍卫生与书桌整理");
        validDraft.put("dailyEssay", essay220);
        validDraft.put("dailyImages", List.of("http://localhost:9000/labor-files/handbook_img/d1.jpg"));
        validDraft.put("serviceTitle", "社区普法志愿服务");
        validDraft.put("serviceEssay", essay220);
        validDraft.put("serviceImages", List.of("http://localhost:9000/labor-files/handbook_img/s1.jpg"));
        validDraft.put("proStoryTitle", "民商事调解室里的成长印记");
        validDraft.put("proStoryEssay", story1600);
        validDraft.put("proImages", List.of(Map.of(
                "url", "http://localhost:9000/labor-files/handbook_img/p1.jpg",
                "afterParagraph", 1,
                "caption", "调解现场"
        )));
        validDraft.put("valueAddedItems", List.of(Map.of(
                "category", "HONOR",
                "itemTitle", "2026年校级优秀共青团员",
                "proofImages", List.of("http://localhost:9000/labor-files/handbook_img/h1.jpg")
        )));

        mockMvc.perform(put("/api/v1/student/handbooks/2026-2027-1/draft")
                        .header("Authorization", stu2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validDraft)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/student/handbooks/2026-2027-1/submit")
                        .header("Authorization", stu2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.submitStatus").value(1));

        mockMvc.perform(post("/api/v1/student/handbooks/2026-2027-1/withdraw")
                        .header("Authorization", stu2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.submitStatus").value(0));
    }

    @Test
    @Order(2)
    @DisplayName("测试2：验证标准 Word (.docx) 像素级导出，使用 Apache POI XWPFDocument 逐项深度断言字体/字号/缩进/间距/合并表与图片嵌入")
    void shouldRenderStandardDocxPassingOoxmlAssertions() throws Exception {
        String stu1Token = loginBearer("2024010101", "Student@123");

        MvcResult dlRes = mockMvc.perform(get("/api/v1/handbooks/1/download-docx")
                        .header("Authorization", stu1Token))
                .andExpect(status().isOk())
                .andReturn();

        byte[] docxBytes = dlRes.getResponse().getContentAsByteArray();
        assertThat(docxBytes.length).isGreaterThan(8000);

        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(docxBytes))) {
            // 收集全文段落（包含表格内部所有单元格段落）
            List<XWPFParagraph> allParagraphs = new ArrayList<>(doc.getParagraphs());
            StringBuilder fullText = new StringBuilder();
            for (XWPFParagraph p : doc.getParagraphs()) {
                fullText.append(p.getText()).append("\n");
            }
            for (XWPFTable tbl : doc.getTables()) {
                for (XWPFTableRow row : tbl.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        allParagraphs.addAll(cell.getParagraphs());
                        fullText.append(cell.getText()).append("\n");
                    }
                }
            }

            String text = fullText.toString();
            // 1. 验证封面真实档案信息、手册使用说明、智慧树完成打勾，且绝对无示例残留字样
            assertThat(text).contains("山东政法学院", "劳动修养评价手册", "法学院", "2024级法学1班", "王明远", "2024010101");
            assertThat(text).contains("手册使用说明", "已√");
            assertThat(text).doesNotContain("以上内容仅供参考", "请删除示例内容");

            // 2. 定位专业劳动自拟题目段落 -> 断言黑体、四号(14pt)、加粗、纯黑、居中
            XWPFParagraph storyTitleP = allParagraphs.stream()
                    .filter(p -> "卷宗里的民生温度——我在历下区法律援助中心的实习故事".equals(p.getText().trim()))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("未找到专业劳动自拟题目段落"));
            assertThat(storyTitleP.getAlignment()).isEqualTo(ParagraphAlignment.CENTER);
            XWPFRun titleRun = storyTitleP.getRuns().get(0);
            assertThat(titleRun.getFontFamily()).contains("黑体");
            assertThat(titleRun.getFontSizeAsDouble()).isEqualTo(14.0);
            assertThat(titleRun.isBold()).isTrue();
            assertThat(titleRun.getColor()).isEqualToIgnoringCase("000000");

            // 3. 定位正文阐述段落 -> 断言宋体、小四(12pt)、纯黑(000000)、首行缩进生效、段前段后间距为 0
            XWPFParagraph bodyEssayP = allParagraphs.stream()
                    .filter(p -> p.getText().contains("初秋的济南天高云淡"))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("未找到专业劳动正文阐述段落"));
            XWPFRun bodyRun = bodyEssayP.getRuns().get(0);
            assertThat(bodyRun.getFontFamily()).contains("宋体");
            assertThat(bodyRun.getFontSizeAsDouble()).isEqualTo(12.0);
            assertThat(bodyRun.getColor()).isEqualToIgnoringCase("000000");
            assertThat(bodyEssayP.getIndentationFirstLine()).isGreaterThan(0);
            assertThat(bodyEssayP.getSpacingBefore()).isEqualTo(0);
            assertThat(bodyEssayP.getSpacingAfter()).isEqualTo(0);

            // 4. 定位《个人增值评价明细表》断言三类数量(2, 2, 1)与纵向合并总计(5)
            XWPFTable vaTable = doc.getTables().stream()
                    .filter(t -> t.getText().contains("个人增值评价明细表"))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("未找到《个人增值评价明细表》"));
            String vaTblText = vaTable.getText();
            assertThat(vaTblText).contains("荣誉奖项类", "（ 2 ）项", "资格证书类", "作品论文类", "（ 1 ）项", "（ 5 ）项");

            // 5. 断言文档内成功嵌入多张图片（理论1 + 日常2 + 服务2 + 专业2 + 增值5 = 12张 >= 4）
            assertThat(doc.getAllPictures().size()).isGreaterThanOrEqualTo(4);
        }
    }

    @Test
    @Order(3)
    @DisplayName("测试3：验证 content_hash 导出秒级缓存命中、修改后重算刷新，以及毕业封存期写拦截(403)但只读导出放行(200)")
    void shouldHitContentHashCacheAndAllowReadOnlyExportForArchivedClass() throws Exception {
        String stu1Token = loginBearer("2024010101", "Student@123");
        String adminToken = loginBearer("admin", "Admin@123456");

        // 1. 紧接测试2再次导出（内容未变更） -> 必须命中 content_hash 缓存且 docxSha256 不变
        MvcResult cacheHitRes = mockMvc.perform(post("/api/v1/handbooks/1/export-docx")
                        .header("Authorization", stu1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cacheHit").value(true))
                .andReturn();
        JsonNode hitNode = objectMapper.readTree(cacheHitRes.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("data");
        String oldContentHash = hitNode.path("contentHash").asText();
        String oldDocxSha = hitNode.path("docxSha256").asText();

        // 2. 学生撤回手册 -> 修改理论心得 -> 重新导出，断言 cacheHit=false 且 contentHash 与 docxSha256 均已更新
        mockMvc.perform(post("/api/v1/student/handbooks/2026-2027-1/withdraw")
                        .header("Authorization", stu1Token))
                .andExpect(status().isOk());

        MvcResult currentHbRes = mockMvc.perform(get("/api/v1/student/handbooks/2026-2027-1")
                        .header("Authorization", stu1Token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode currentData = objectMapper.readTree(currentHbRes.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("data");
        Map<String, Object> modifiedDraft = objectMapper.convertValue(currentData, Map.class);
        modifiedDraft.put("theoryEssay", currentData.path("theoryEssay").asText() + "新增一句课程反思用于触发内容哈希更新。");

        mockMvc.perform(put("/api/v1/student/handbooks/2026-2027-1/draft")
                        .header("Authorization", stu1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(modifiedDraft)))
                .andExpect(status().isOk());

        MvcResult reExportRes = mockMvc.perform(post("/api/v1/handbooks/1/export-docx")
                        .header("Authorization", stu1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cacheHit").value(false))
                .andReturn();
        JsonNode newNode = objectMapper.readTree(reExportRes.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("data");
        assertThat(newNode.path("contentHash").asText()).isNotEqualTo(oldContentHash);
        assertThat(newNode.path("docxSha256").asText()).isNotEqualTo(oldDocxSha);

        // 3. 将法学1班(id=1)切换为 2-毕业封存只读期：修改草稿严格返回 403，查询手册与导出 .docx 正常返回 200！
        String freezeClass1 = """
                {
                  "deptId": 1,
                  "majorName": "法学",
                  "className": "2024级法学1班",
                  "enrollYear": 2024,
                  "graduationDate": "2028-07-01",
                  "lifecycleStatus": 2
                }
                """;
        mockMvc.perform(put("/api/v1/admin/classes/1")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(freezeClass1))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/student/handbooks/2026-2027-1/draft")
                        .header("Authorization", stu1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(modifiedDraft)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        mockMvc.perform(get("/api/v1/student/handbooks/2026-2027-1")
                        .header("Authorization", stu1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.classLifecycleStatus").value(2));

        mockMvc.perform(get("/api/v1/handbooks/1/download-docx")
                        .header("Authorization", stu1Token))
                .andExpect(status().isOk());

        // 恢复法学1班为 1-在校活跃期
        mockMvc.perform(put("/api/v1/admin/classes/1")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(freezeClass1.replace("\"lifecycleStatus\": 2", "\"lifecycleStatus\": 1")))
                .andExpect(status().isOk());
    }

    @Test
    @Order(4)
    @DisplayName("测试4：验证教师跨班查阅与导出学生手册的 @TeacherClassScope 403 越权隔离")
    void shouldEnforceTeacherScopeOnHandbookViewAndExport() throws Exception {
        String zhangToken = loginBearer("T2026001", "Teacher@123");

        // 1. 张老师查询本人绑定的法学1班(classId=1)手册进度 -> 200
        mockMvc.perform(get("/api/v1/teacher/handbooks")
                        .param("classId", "1")
                        .header("Authorization", zhangToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.students.total").value(2));

        // 2. 张老师查看与导出法学1班学生手册(id=1) -> 200
        mockMvc.perform(get("/api/v1/teacher/handbooks/1")
                        .header("Authorization", zhangToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("2024010101"));

        mockMvc.perform(post("/api/v1/handbooks/1/export-docx")
                        .header("Authorization", zhangToken))
                .andExpect(status().isOk());

        // 3. 张老师越权查询李老师绑定的民商法1班(classId=3)手册列表 -> 严格 403
        mockMvc.perform(get("/api/v1/teacher/handbooks")
                        .param("classId", "3")
                        .header("Authorization", zhangToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        // 4. 张老师越权查看与导出民商法1班学生手册(id=2) -> 严格 403
        mockMvc.perform(get("/api/v1/teacher/handbooks/2")
                        .header("Authorization", zhangToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        mockMvc.perform(post("/api/v1/handbooks/2/export-docx")
                        .header("Authorization", zhangToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }
}
