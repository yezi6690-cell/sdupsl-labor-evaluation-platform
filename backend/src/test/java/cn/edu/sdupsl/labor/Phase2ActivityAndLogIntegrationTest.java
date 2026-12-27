package cn.edu.sdupsl.labor;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.dao.SaTokenDaoDefaultImpl;
import cn.edu.sdupsl.labor.entity.ActCrawlActivity;
import cn.edu.sdupsl.labor.entity.ActCrawlSource;
import cn.edu.sdupsl.labor.mapper.ActCrawlActivityMapper;
import cn.edu.sdupsl.labor.mapper.ActCrawlSourceMapper;
import cn.edu.sdupsl.labor.service.ActivityCrawlerService;
import cn.edu.sdupsl.labor.service.PracticeLogService;
import cn.edu.sdupsl.labor.vo.crawler.CrawlTriggerReportVO;
import cn.idev.excel.FastExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.MinioClient;
import okhttp3.Headers;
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

import javax.sql.DataSource;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:sdupsl_labor_m2_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE"
})
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class Phase2ActivityAndLogIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private ActivityCrawlerService crawlerService;

    @Autowired
    private ActCrawlActivityMapper crawlActivityMapper;

    @Autowired
    private ActCrawlSourceMapper crawlSourceMapper;

    @MockBean
    private MinioClient minioClient;

    private static boolean schemaLoaded = false;
    private static Long sharedEventId;

    @BeforeEach
    void setUpM2TestEnv() throws Exception {
        if (!(SaManager.getSaTokenDao() instanceof SaTokenDaoDefaultImpl)) {
            SaManager.setSaTokenDao(new SaTokenDaoDefaultImpl());
        }
        if (!schemaLoaded) {
            executeSqlFileIntoH2("V1__init_foundation.sql");
            executeSqlFileIntoH2("V2__init_activities_and_logs.sql");
            schemaLoaded = true;
        }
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
    @DisplayName("测试1：活动报名名额控制、班级可见范围拦截、取消重报无冲突及毕业封存期 @CheckClassActive 403保护")
    void shouldEnforceQuotaClassScopeCancelResignupAndArchiveGuard() throws Exception {
        String adminToken = loginBearer("admin", "Admin@123456");

        // 0. 新增第3名法学1班测试学生 2024010103，用于验证 max_quota=2 时的第3人满额拦截
        String addThirdStu = """
                {
                  "username": "2024010103",
                  "realName": "孙景行",
                  "roleType": "STUDENT",
                  "classId": 1,
                  "phone": "15605310103",
                  "initialPassword": "Student@123"
                }
                """;
        mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addThirdStu))
                .andExpect(status().isOk());

        // 1. 创建 max_quota=2 且限定仅限法学1班(id=1)可报名的活动
        String createEventJson = """
                {
                  "semesterCode": "2026-2027-1",
                  "title": "法学1班定向社区法律咨询实践营",
                  "laborType": "SERVICE",
                  "description": "面向2024级法学1班定向招募2名志愿者开展普法咨询。",
                  "location": "历下区司法所实践基地",
                  "eventStartTime": "2027-05-20 09:00:00",
                  "eventEndTime": "2027-05-20 12:00:00",
                  "signupDeadline": "2027-05-15 23:59:59",
                  "maxQuota": 2,
                  "scopeClassIds": [1],
                  "extFormSchema": [
                    {"fieldKey": "clothSize", "label": "志愿马甲尺码", "fieldType": "SELECT", "required": true, "options": ["M", "L", "XL"]},
                    {"fieldKey": "specialty", "label": "个人特长", "fieldType": "TEXT", "required": false},
                    {"fieldKey": "applyDoc", "label": "报名申请表", "fieldType": "FILE", "required": false}
                  ],
                  "status": 1
                }
                """;
        MvcResult createRes = mockMvc.perform(post("/api/v1/admin/events")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createEventJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.maxQuota").value(2))
                .andReturn();
        sharedEventId = objectMapper.readTree(createRes.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("id").asLong();

        // 2. 非法学1班学生（民商法1班 2024020101）尝试报名 -> 严格返回 403 越权拦截
        String civilStuToken = loginBearer("2024020101", "Student@123");
        String signupPayload = """
                {
                  "contactPhone": "15605310301",
                  "extFormData": {"clothSize": "L", "specialty": "民商法咨询"},
                  "attachments": []
                }
                """;
        mockMvc.perform(post("/api/v1/student/events/" + sharedEventId + "/signup")
                        .header("Authorization", civilStuToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupPayload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        // 3. 法学1班第1名学生(2024010101)与第2名学生(2024010102)先后报名成功
        String stu1Token = loginBearer("2024010101", "Student@123");
        String stu1Body = """
                {
                  "contactPhone": "15605310101",
                  "extFormData": {"clothSize": "L", "specialty": "宪法与民法宣讲"},
                  "attachments": [
                    {
                      "fieldKey": "applyDoc",
                      "originalName": "王明远报名表.pdf",
                      "objectKey": "signup_att/20261217/mock_apply_doc.pdf",
                      "url": "http://localhost:9000/labor-files/signup_att/20261217/mock_apply_doc.pdf"
                    }
                  ]
                }
                """;
        mockMvc.perform(post("/api/v1/student/events/" + sharedEventId + "/signup")
                        .header("Authorization", stu1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(stu1Body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.signupStatus").value(1));

        String stu2Token = loginBearer("2024010102", "Student@123");
        String stu2Body = """
                {
                  "contactPhone": "15605310102",
                  "extFormData": {"clothSize": "M", "specialty": "现场秩序引导"},
                  "attachments": []
                }
                """;
        mockMvc.perform(post("/api/v1/student/events/" + sharedEventId + "/signup")
                        .header("Authorization", stu2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(stu2Body))
                .andExpect(status().isOk());

        // 4. 第3名同班学生(2024010103)抢报 -> 触发满额拦截
        String stu3Token = loginBearer("2024010103", "Student@123");
        mockMvc.perform(post("/api/v1/student/events/" + sharedEventId + "/signup")
                        .header("Authorization", stu3Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(stu2Body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("手慢了，活动名额已满"));

        // 5. 第1名学生取消报名 -> current_count 减为 1；随后修改表单重新报名成功（无唯一索引异常）
        mockMvc.perform(post("/api/v1/student/events/" + sharedEventId + "/cancel")
                        .header("Authorization", stu1Token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/admin/events/" + sharedEventId + "/stats")
                        .header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.validSignupCount").value(1))
                .andExpect(jsonPath("$.data.remainingQuota").value(1));

        String stu1ResignupBody = stu1Body.replace("\"clothSize\": \"L\"", "\"clothSize\": \"XL\"");
        mockMvc.perform(post("/api/v1/student/events/" + sharedEventId + "/signup")
                        .header("Authorization", stu1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(stu1ResignupBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.signupStatus").value(1));

        // 6. 将法学1班设为 2-毕业封存只读期，验证学生取消报名与新建平时日志均被 @CheckClassActive 拦截返回 403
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

        mockMvc.perform(post("/api/v1/student/events/" + sharedEventId + "/cancel")
                        .header("Authorization", stu1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("当前班级档案已毕业封存，仅支持只读查阅与下载"));

        String dummyLog = """
                {
                  "laborType": "DAILY",
                  "title": "封存期写保护测试",
                  "content": "测试在毕业封存期新建日志会被拦截。",
                  "occurDate": "2026-10-12",
                  "imageUrls": []
                }
                """;
        mockMvc.perform(post("/api/v1/student/logs")
                        .header("Authorization", stu1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(dummyLog))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        // 恢复法学1班为 1-在校活跃期
        mockMvc.perform(put("/api/v1/admin/classes/1")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(freezeClass1.replace("\"lifecycleStatus\": 2", "\"lifecycleStatus\": 1")))
                .andExpect(status().isOk());
    }

    @Test
    @Order(2)
    @DisplayName("测试2：验证活动报名资料一键 ZIP 打包导出，包含 FastExcel 动态扩展列汇总表及重命名后的学生附件")
    void shouldExportValidZipWithDynamicExcelAndAttachments() throws Exception {
        String adminToken = loginBearer("admin", "Admin@123456");

        byte[] mockPdfBytes = "%PDF-1.4 mock-sdupsl-signup-attachment".getBytes(StandardCharsets.UTF_8);
        GetObjectResponse mockResp = new GetObjectResponse(
                Headers.of(), "labor-files", null, "signup_att/20261217/mock_apply_doc.pdf",
                new ByteArrayInputStream(mockPdfBytes)
        );
        when(minioClient.getObject(any(GetObjectArgs.class))).thenReturn(mockResp);

        MvcResult zipRes = mockMvc.perform(get("/api/v1/admin/events/" + sharedEventId + "/export-zip")
                        .header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andReturn();

        byte[] zipBytes = zipRes.getResponse().getContentAsByteArray();
        assertThat(zipBytes.length).isGreaterThan(500);

        byte[] excelBytes = null;
        String attachmentEntryName = null;
        byte[] attachmentBytes = null;

        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zipBytes))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                byte[] content = zis.readAllBytes();
                if (entry.getName().endsWith("_报名汇总表.xlsx")) {
                    excelBytes = content;
                } else if (entry.getName().startsWith("附件材料/")) {
                    attachmentEntryName = entry.getName();
                    attachmentBytes = content;
                }
            }
        }

        assertThat(excelBytes).isNotNull();
        assertThat(attachmentEntryName).contains("2024级法学1班_2024010101_王明远");
        assertThat(attachmentBytes).isEqualTo(mockPdfBytes);

        // 使用 FastExcel 解析压缩包内的 .xlsx 汇总表，断言包含动态表头和学生重新报名后的最新值 "XL"
        List<Map<Integer, String>> parsedRows = FastExcel.read(new ByteArrayInputStream(excelBytes))
                .sheet()
                .headRowNumber(0)
                .doReadSync();
        assertThat(parsedRows.size()).isGreaterThanOrEqualTo(3); // 1行表头 + 2名有效报名学生
        Map<Integer, String> headerRow = parsedRows.get(0);
        assertThat(headerRow.values()).contains("学号", "姓名", "志愿马甲尺码", "个人特长");

        boolean foundUpdatedStudent = parsedRows.stream().skip(1).anyMatch(row ->
                row.values().contains("2024010101")
                        && row.values().contains("王明远")
                        && row.values().contains("XL")
                        && row.values().contains("宪法与民法宣讲")
        );
        assertThat(foundUpdatedStudent).isTrue();
    }

    @Test
    @Order(3)
    @DisplayName("测试3：验证 Jsoup 列表/详情解析、相对链接转绝对链接、关键词过滤、MD5 去重及连续空列表改版预警递增")
    void shouldParseHtmlFilterKeywordsDeduplicateAndTrackEmptyAlerts() {
        String listUrl = "https://www.sdupsl.edu.cn/szgg1.htm";
        String mockListHtml = """
                <html><body>
                  <div class="fanyeliebiao">
                    <ul>
                      <li class="fanyeliebiaoli">
                        <a class="fanyeliebiaolia" href="info/1018/9901.htm">关于开展2026年校园法律援助志愿服务招募的通知</a>
                        <p class="fanyeliebiaolip">2026-10-15</p>
                      </li>
                      <li class="fanyeliebiaoli">
                        <a class="fanyeliebiaolia" href="info/1018/9902.htm">关于校园冬季供暖管道试水检修的公告</a>
                        <p class="fanyeliebiaolip">2026-10-14</p>
                      </li>
                    </ul>
                  </div>
                </body></html>
                """;
        String mockDetailHtml = """
                <html><body>
                  <div class="v_news_content">
                    <p>为深化法学专业与劳动教育融合，现面向全校招募2026年校园法律援助志愿服务骨干，参与社区普法与咨询值班。</p>
                    <p>请有意向同学下载附件：<a href="/docs/law_aid_apply_2026.docx">法律援助志愿服务报名申请表.docx</a></p>
                  </div>
                </body></html>
                """;

        Map<String, String> htmlMap = new HashMap<>();
        htmlMap.put(listUrl, mockListHtml);
        htmlMap.put("https://www.sdupsl.edu.cn/info/1018/9901.htm", mockDetailHtml);

        // 1. 首次采集：仅命中“法律援助/志愿服务/招募”的1条通知，供暖检修通知被关键词白名单过滤
        CrawlTriggerReportVO run1 = crawlerService.triggerCrawlWithFetcher(1L, htmlMap::get, false);
        assertThat(run1.getTotalFoundItems()).isEqualTo(2);
        assertThat(run1.getNewlyInserted()).isEqualTo(1);
        assertThat(run1.getSkippedDuplicates()).isEqualTo(0);

        ActCrawlActivity saved = crawlActivityMapper.selectOne(
                new LambdaQueryWrapper<ActCrawlActivity>()
                        .eq(ActCrawlActivity::getOriginUrl, "https://www.sdupsl.edu.cn/info/1018/9901.htm")
        );
        assertThat(saved).isNotNull();
        assertThat(saved.getApplyUrl()).isEqualTo("https://www.sdupsl.edu.cn/docs/law_aid_apply_2026.docx");
        assertThat(saved.getSummary()).contains("法律援助志愿服务");

        // 2. 重复采集同一份 HTML：基于 url_hash 32位MD5 零重复入库
        CrawlTriggerReportVO run2 = crawlerService.triggerCrawlWithFetcher(1L, htmlMap::get, false);
        assertThat(run2.getNewlyInserted()).isEqualTo(0);
        assertThat(run2.getSkippedDuplicates()).isEqualTo(1);

        // 3. 模拟官网改版导致空列表 HTML 连续出现 3 次 -> consecutive_empty_count 递增至 3
        for (int i = 1; i <= 3; i++) {
            CrawlTriggerReportVO emptyRun = crawlerService.triggerCrawlWithFetcher(1L, url -> "<html><body><div>改版后无匹配节点</div></body></html>", false);
            assertThat(emptyRun.getDetails().get(0).getConsecutiveEmptyCount()).isEqualTo(i);
        }
        ActCrawlSource updatedSource = crawlSourceMapper.selectById(1L);
        assertThat(updatedSource.getConsecutiveEmptyCount()).isEqualTo(3);
    }

    @Test
    @Order(4)
    @DisplayName("测试4：验证平时图文实践日志分阶段追加合并字数/去重图片、拒绝视频及教师跨班 403 越权隔离")
    void shouldAppendPracticeStagesAndEnforceTeacherLogIsolation() throws Exception {
        String stu1Token = loginBearer("2024010101", "Student@123");

        // 1. 严禁上传视频链接校验
        String videoAttempt = """
                {
                  "laborType": "PRO",
                  "title": "违规视频链接测试",
                  "content": "测试纯图文架构拦截视频URL",
                  "occurDate": "2026-10-16",
                  "imageUrls": ["http://localhost:9000/labor-files/practice_img/demo.mp4"]
                }
                """;
        mockMvc.perform(post("/api/v1/student/logs")
                        .header("Authorization", stu1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(videoAttempt))
                .andExpect(status().isBadRequest());

        // 2. 正常创建专业劳动图文日志
        String initialContent = "第一周赴济南历下区法律援助中心报到，协助整理民商事卷宗二十余册。";
        String createLogJson = """
                {
                  "semesterCode": "2026-2027-1",
                  "linkedEventId": 2,
                  "laborType": "PRO",
                  "title": "历下区法律援助中心专业劳动见习手记",
                  "content": "%s",
                  "occurDate": "2026-10-16",
                  "location": "历下区法律援助中心",
                  "imageUrls": ["http://localhost:9000/labor-files/practice_img/20261016/p1.jpg"]
                }
                """.formatted(initialContent);

        MvcResult logRes = mockMvc.perform(post("/api/v1/student/logs")
                        .header("Authorization", stu1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createLogJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.wordCount").value(PracticeLogService.countPureWords(initialContent)))
                .andReturn();
        long createdLogId = objectMapper.readTree(logRes.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("id").asLong();

        // 3. 分阶段动态追加图文并开启同步汇总（含1张重复图+1张新图，验证图片去重合并及字数重算）
        String stageNote = "第二周跟随指导律师旁听合同纠纷庭审，完成庭审笔录摘记与法律文书初稿撰写。";
        String stageJson = """
                {
                  "note": "%s",
                  "images": [
                    "http://localhost:9000/labor-files/practice_img/20261016/p1.jpg",
                    "http://localhost:9000/labor-files/practice_img/20261023/p2.jpg"
                  ],
                  "appendToMainContent": true
                }
                """.formatted(stageNote);

        int expectedWords = PracticeLogService.countPureWords(initialContent + "\n\n" + stageNote);
        mockMvc.perform(post("/api/v1/student/logs/" + createdLogId + "/stages")
                        .header("Authorization", stu1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(stageJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stageUpdates.length()").value(1))
                .andExpect(jsonPath("$.data.imageUrls.length()").value(2))
                .andExpect(jsonPath("$.data.wordCount").value(expectedWords));

        // 4. 教师跨班权限隔离验证：张老师 T2026001（绑定法学1班、法学2班）
        String zhangToken = loginBearer("T2026001", "Teacher@123");

        // 4.1 查询本人所辖法学1班(classId=1)日志 -> 返回 200 且包含王明远日志
        mockMvc.perform(get("/api/v1/teacher/logs")
                        .param("classId", "1")
                        .header("Authorization", zhangToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.logs.total").value(2));

        // 4.2 越权查询李老师所辖民商法1班(classId=3)日志列表 -> 严格返回 403
        mockMvc.perform(get("/api/v1/teacher/logs")
                        .param("classId", "3")
                        .header("Authorization", zhangToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        // 4.3 越权查看李老师所辖民商法1班学生(id=8)预置日志(id=2)详情 -> 严格返回 403
        mockMvc.perform(get("/api/v1/teacher/logs/2")
                        .header("Authorization", zhangToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }
}
