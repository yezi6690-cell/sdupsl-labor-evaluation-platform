package cn.edu.sdupsl.labor;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.dao.SaTokenDaoDefaultImpl;
import cn.idev.excel.FastExcel;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.StatObjectResponse;
import okhttp3.Headers;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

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
        "spring.datasource.url=jdbc:h2:mem:sdupsl_labor_m4_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE"
})
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class Phase4TeachingGradingAndReportIntegrationTest {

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

    @BeforeEach
    void setUpM4TestEnv() throws Exception {
        if (!(SaManager.getSaTokenDao() instanceof SaTokenDaoDefaultImpl)) {
            SaManager.setSaTokenDao(new SaTokenDaoDefaultImpl());
        }
        if (!schemaLoaded) {
            executeSqlFileIntoH2("V1__init_foundation.sql");
            executeSqlFileIntoH2("V2__init_activities_and_logs.sql");
            executeSqlFileIntoH2("V3__init_handbook_and_value_added.sql");
            executeSqlFileIntoH2("V4__init_teaching_discussion_and_report.sql");
            schemaLoaded = true;
        }
        wireInMemoryMinioMock();
    }

    private void wireInMemoryMinioMock() throws Exception {
        when(minioClient.bucketExists(any())).thenReturn(true);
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
            byte[] data = IN_MEMORY_MINIO.computeIfAbsent(args.object(), k -> generateSamplePngBytes(k));
            return new GetObjectResponse(
                    Headers.of(), "labor-files", "", args.object(), new ByteArrayInputStream(data));
        });
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", username,
                                "password", password
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
        return root.path("data").path("tokenValue").asText();
    }

    // =========================================================================
    // 测试 1：教学资源班级权限校验、禁传视频文件拦截与学习进度统计
    // =========================================================================

    @Test
    @Order(1)
    @DisplayName("M4-Test1: 教学资源禁传.mp4视频、跨班403拦截与学习打卡进度统计")
    void testCourseResourcePermissionsAndProgress() throws Exception {
        String zhangToken = loginAndGetToken("T2026001", "Teacher@123");
        String stu1Token = loginAndGetToken("2024010101", "Student@123");
        String stu3Token = loginAndGetToken("2024020101", "Student@123");

        // 1. 尝试发布 .mp4 原始视频文件对象 -> 必须拒绝 (400)
        mockMvc.perform(post("/api/v1/teacher/resources")
                        .header("Authorization", "Bearer " + zhangToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "semesterCode", "2026-2027-1",
                                "resType", "VIDEO_LINK",
                                "title", "非法视频直链测试",
                                "url", "http://localhost:9000/labor-files/courseware/lecture.mp4",
                                "targetClassIds", List.of(1)
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        // 2. 张老师尝试绑定李老师所辖民商法1班(classId=3) -> 严格 403
        mockMvc.perform(post("/api/v1/teacher/resources")
                        .header("Authorization", "Bearer " + zhangToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "semesterCode", "2026-2027-1",
                                "resType", "VIDEO_LINK",
                                "title", "跨班越权发布测试",
                                "url", "https://www.zhihuishu.com/course/law101",
                                "targetClassIds", List.of(3)
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        // 3. 张老师合法发布外部视频链接与 PDF 课件面向法学1班(classId=1)
        mockMvc.perform(post("/api/v1/teacher/resources")
                        .header("Authorization", "Bearer " + zhangToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "semesterCode", "2026-2027-1",
                                "resType", "VIDEO_LINK",
                                "title", "中国大学MOOC-新时代劳动教育导学",
                                "url", "https://www.icourse163.org/course/SDUPSL-1001",
                                "targetClassIds", List.of(1),
                                "isRequired", 1
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        MvcResult pdfRes = mockMvc.perform(post("/api/v1/teacher/resources")
                        .header("Authorization", "Bearer " + zhangToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "semesterCode", "2026-2027-1",
                                "resType", "FILE",
                                "title", "2026秋季劳动教育实务讲义.pdf",
                                "url", "http://localhost:9000/labor-files/courseware/autumn_guide.pdf",
                                "fileExt", "pdf",
                                "fileSize", 204800,
                                "targetClassIds", List.of(1),
                                "isRequired", 1
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn();
        long pdfResourceId = objectMapper.readTree(pdfRes.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("id").asLong();

        // 4. 非目标班级学生(民商法1班 2024020101)尝试打卡学习 -> 严格 403
        mockMvc.perform(post("/api/v1/student/resources/" + pdfResourceId + "/learn")
                        .header("Authorization", "Bearer " + stu3Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        // 5. 法学1班学生(2024010101)打卡学习 -> 200 且 learned=true
        mockMvc.perform(post("/api/v1/student/resources/" + pdfResourceId + "/learn")
                        .header("Authorization", "Bearer " + stu1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.learned").value(true))
                .andExpect(jsonPath("$.data.myViewTimes").value(1));

        // 6. 张老师查询该课件学习进度 -> 总人数2，已学1(王明远)，未学1(林知夏)
        mockMvc.perform(get("/api/v1/teacher/resources/" + pdfResourceId + "/progress")
                        .header("Authorization", "Bearer " + zhangToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalTargetStudents").value(2))
                .andExpect(jsonPath("$.data.learnedCount").value(1))
                .andExpect(jsonPath("$.data.unlearnedCount").value(1))
                .andExpect(jsonPath("$.data.learnedStudents[0].username").value("2024010101"))
                .andExpect(jsonPath("$.data.unlearnedStudents[0].username").value("2024010102"));
    }

    // =========================================================================
    // 测试 2：五维分屏打分、退回重交闭环、Word 成绩总表回填与全班 ZIP 打包
    // =========================================================================

    @Test
    @Order(2)
    @DisplayName("M4-Test2: 五维打分校验、跨班403、Word成绩总表回填、退回重交闭环与全班ZIP打包")
    void testGradingReturnWordBackfillAndBatchZipExport() throws Exception {
        String zhangToken = loginAndGetToken("T2026001", "Teacher@123");
        String liToken = loginAndGetToken("T2026002", "Teacher@123");
        String stu1Token = loginAndGetToken("2024010101", "Student@123");

        String teacherComment = "专业实习故事真挚详实，民法典普法服务卓有成效，展现出优秀的山政学子修养！";

        // 1. 分项分值越界 (scoreTheory = 31 > 30) -> 400
        mockMvc.perform(post("/api/v1/teacher/handbooks/1/grade")
                        .header("Authorization", "Bearer " + zhangToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scoreTheory", 31,
                                "scoreDaily", 9,
                                "scoreService", 9.5,
                                "scorePro", 27.5,
                                "scoreValueAdded", 18,
                                "overallComment", teacherComment
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));

        // 2. 李老师越权批阅张老师所辖法学1班手册(id=1) -> 严格 403
        mockMvc.perform(post("/api/v1/teacher/handbooks/1/grade")
                        .header("Authorization", "Bearer " + liToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scoreTheory", 28,
                                "scoreDaily", 9,
                                "scoreService", 9.5,
                                "scorePro", 27.5,
                                "scoreValueAdded", 18
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        // 3. 退回修改 -> 学生重新编辑并提交闭环验证
        mockMvc.perform(post("/api/v1/teacher/handbooks/1/return")
                        .header("Authorization", "Bearer " + zhangToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "returnReason", "请进一步核对个人增值材料的备注年份说明"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.submitStatus").value(2))
                .andExpect(jsonPath("$.data.returnReason").value("请进一步核对个人增值材料的备注年份说明"));

        // 学生处于 2-退回修改 状态时可重新提交批阅 -> 状态恢复 1-待批阅
        mockMvc.perform(post("/api/v1/student/handbooks/2026-2027-1/submit")
                        .header("Authorization", "Bearer " + stu1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.submitStatus").value(1));

        // 4. 张老师五维合法打分：28 + 9 + 9.5 + 27.5 + 18 = 92.0
        mockMvc.perform(post("/api/v1/teacher/handbooks/1/grade")
                        .header("Authorization", "Bearer " + zhangToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "scoreTheory", 28,
                                "scoreDaily", 9,
                                "scoreService", 9.5,
                                "scorePro", 27.5,
                                "scoreValueAdded", 18,
                                "overallComment", teacherComment
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.submitStatus").value(3))
                .andExpect(jsonPath("$.data.grade.scorePracticeSum").value(46.0))
                .andExpect(jsonPath("$.data.grade.scoreTotal").value(92.0));

        // 5. 导出 .docx 并用 XWPFDocument 断言末页自动包含《课程考核成绩评定总表》、92.0 及教师评语
        MvcResult docxRes = mockMvc.perform(get("/api/v1/handbooks/1/download-docx")
                        .header("Authorization", "Bearer " + zhangToken))
                .andExpect(status().isOk())
                .andReturn();
        byte[] docxBytes = docxRes.getResponse().getContentAsByteArray();
        assertThat(docxBytes.length).isGreaterThan(3000);

        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(docxBytes))) {
            String fullText = extractAllText(doc);
            assertThat(fullText).contains("课程考核成绩评定总表");
            assertThat(fullText).contains("92.0");
            assertThat(fullText).contains(teacherComment);
        }

        // 6. 李老师越权批量打包法学1班 -> 403
        mockMvc.perform(get("/api/v1/teacher/classes/1/batch-export-zip")
                        .param("semesterCode", "2026-2027-1")
                        .header("Authorization", "Bearer " + liToken))
                .andExpect(status().isForbidden());

        // 7. 张老师一键打包导出法学1班 ZIP（含全班成绩单 .xlsx + 学生标准 .docx）
        MvcResult zipRes = mockMvc.perform(get("/api/v1/teacher/classes/1/batch-export-zip")
                        .param("semesterCode", "2026-2027-1")
                        .header("Authorization", "Bearer " + zhangToken))
                .andExpect(status().isOk())
                .andReturn();
        byte[] zipBytes = zipRes.getResponse().getContentAsByteArray();

        Map<String, byte[]> zipFiles = new HashMap<>();
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zipBytes))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                zipFiles.put(entry.getName(), zis.readAllBytes());
            }
        }

        String excelKey = zipFiles.keySet().stream().filter(k -> k.endsWith(".xlsx")).findFirst().orElse(null);
        String docxKey = zipFiles.keySet().stream().filter(k -> k.endsWith(".docx")).findFirst().orElse(null);
        assertThat(excelKey).isNotNull();
        assertThat(docxKey).isNotNull();
        assertThat(docxKey).contains("2024010101");

        List<Map<Integer, String>> excelRows = FastExcel.read(new ByteArrayInputStream(zipFiles.get(excelKey)))
                .sheet()
                .doReadSync();
        boolean foundScore92 = excelRows.stream().anyMatch(row ->
                "2024010101".equals(row.get(1)) && "92.0".equals(row.get(10)));
        assertThat(foundScore92).as("成绩汇总 Excel 应包含学号 2024010101 的总分 92.0").isTrue();
    }

    // =========================================================================
    // 测试 3：讨论组跨班隔离、图文互动、教师加精点评与一键同步平时日志
    // =========================================================================

    @Test
    @Order(3)
    @DisplayName("M4-Test3: 讨论组跨班隔离、图文发帖点赞楼中楼、加精红章点评、同步日志与封存拦截")
    void testDiscussionCommunityAndSyncToLog() throws Exception {
        String zhangToken = loginAndGetToken("T2026001", "Teacher@123");
        String stu1Token = loginAndGetToken("2024010101", "Student@123");
        String stu2Token = loginAndGetToken("2024010102", "Student@123");
        String stu3Token = loginAndGetToken("2024020101", "Student@123");

        // 1. 张老师面向法学1班发起讨论话题
        MvcResult topicRes = mockMvc.perform(post("/api/v1/discussions/topics")
                        .header("Authorization", "Bearer " + zhangToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "semesterCode", "2026-2027-1",
                                "laborType", "PRO",
                                "title", "法律援助中心实习心得交流专题",
                                "promptContent", "请法学1班同学分享在法律援助实践中的收获与实拍照片。",
                                "targetClassIds", List.of(1)
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long topicId = objectMapper.readTree(topicRes.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("id").asLong();

        // 2. 非目标班级学生(民商法1班 2024020101)尝试发帖 -> 严格 403
        mockMvc.perform(post("/api/v1/discussions/topics/" + topicId + "/posts")
                        .header("Authorization", "Bearer " + stu3Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "content", "跨班尝试发帖"
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        // 3. 法学1班学生附带 .mp4 视频发帖 -> 400 拒绝
        mockMvc.perform(post("/api/v1/discussions/topics/" + topicId + "/posts")
                        .header("Authorization", "Bearer " + stu1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "content", "附带视频测试",
                                "imageUrls", List.of("http://localhost:9000/labor-files/clip.mp4")
                        ))))
                .andExpect(status().isBadRequest());

        // 4. 法学1班学生王明远合法发图文帖
        MvcResult postRes = mockMvc.perform(post("/api/v1/discussions/topics/" + topicId + "/posts")
                        .header("Authorization", "Bearer " + stu1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "content", "在历下区法律援助中心协助接待务工人员咨询并整理证据清单，切身体会到法治服务于民的温度与重量。",
                                "imageUrls", List.of("http://localhost:9000/labor-files/handbook_img/disc_real_1.jpg")
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long postId = objectMapper.readTree(postRes.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("id").asLong();

        // 5. 同班同学林知夏点赞 + 一级评论，王明远二级楼中楼回复
        mockMvc.perform(post("/api/v1/discussions/posts/" + postId + "/like")
                        .header("Authorization", "Bearer " + stu2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.liked").value(true))
                .andExpect(jsonPath("$.data.likeCount").value(1));

        MvcResult r1 = mockMvc.perform(post("/api/v1/discussions/posts/" + postId + "/replies")
                        .header("Authorization", "Bearer " + stu2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "content", "证据清单模板很实用，点赞学习！"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long reply1Id = objectMapper.readTree(r1.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("id").asLong();

        mockMvc.perform(post("/api/v1/discussions/posts/" + postId + "/replies")
                        .header("Authorization", "Bearer " + stu1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "parentReplyId", reply1Id,
                                "content", "感谢支持，稍后我把整理要点发到班级群里。"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.parentReplyId").value(reply1Id));

        // 6. 张老师置顶 + 加精 + 红章点评，并查询发言统计
        mockMvc.perform(put("/api/v1/discussions/posts/" + postId + "/moderate")
                        .header("Authorization", "Bearer " + zhangToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "isPinned", 1,
                                "isFeatured", 1,
                                "teacherComment", "立足基层法律援助实务，感悟深刻，特予加精表扬！"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isPinned").value(1))
                .andExpect(jsonPath("$.data.isFeatured").value(1))
                .andExpect(jsonPath("$.data.teacherComment").value("立足基层法律援助实务，感悟深刻，特予加精表扬！"));

        mockMvc.perform(get("/api/v1/discussions/topics/" + topicId + "/participation")
                        .header("Authorization", "Bearer " + zhangToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalStudents").value(2))
                .andExpect(jsonPath("$.data.postedStudents").value(1))
                .andExpect(jsonPath("$.data.unpostedStudents").value(1))
                .andExpect(jsonPath("$.data.participationRate").value(50.0));

        // 7. 王明远一键将该心得帖同步至平时实践记录库 (prac_daily_log)
        mockMvc.perform(post("/api/v1/student/discussions/posts/" + postId + "/sync-to-log")
                        .header("Authorization", "Bearer " + stu1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.laborType").value("PRO"))
                .andExpect(jsonPath("$.data.location").value("活动心得讨论组同步"));

        // 8. 将法学1班设为毕业封存期(lifecycle_status=2) -> 学生发帖严格触发 @CheckClassActive 403
        try {
            updateClassLifecycle(1L, 2);
            mockMvc.perform(post("/api/v1/discussions/topics/" + topicId + "/posts")
                            .header("Authorization", "Bearer " + stu1Token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "content", "毕业封存期尝试发帖"
                            ))))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value(403));
        } finally {
            updateClassLifecycle(1L, 1);
        }
    }

    // =========================================================================
    // 测试 4：年度劳动成长总结报告多维真实数据聚合与毕业封存期只读放行
    // =========================================================================

    @Test
    @Order(4)
    @DisplayName("M4-Test4: 年度劳动成长总结报告多维聚合准确且毕业封存期仍可正常读取")
    void testAnnualReportAggregationAndArchivedRead() throws Exception {
        String stu1Token = loginAndGetToken("2024010101", "Student@123");

        // 1. 生成 2026-2027 学年劳动成长总结报告
        MvcResult genRes = mockMvc.perform(post("/api/v1/student/annual-report/2026-2027/generate")
                        .header("Authorization", "Bearer " + stu1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.yearLabel").value("2026-2027"))
                .andExpect(jsonPath("$.data.metrics.eventSignupCount").value(2))
                .andExpect(jsonPath("$.data.metrics.scoreSource").value("GRADED"))
                .andExpect(jsonPath("$.data.metrics.scoreTotal").value(92.0))
                .andExpect(jsonPath("$.data.metrics.scoreTheory").value(28.0))
                .andExpect(jsonPath("$.data.metrics.scorePro").value(27.5))
                .andExpect(jsonPath("$.data.metrics.valueAddedCount").value(5))
                .andReturn();

        JsonNode data = objectMapper.readTree(genRes.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("data");
        assertThat(data.path("metrics").path("dailyLogCount").asInt()).isGreaterThanOrEqualTo(2);
        assertThat(data.path("metrics").path("totalWordCount").asInt()).isGreaterThan(2000);
        assertThat(data.path("metrics").path("featuredPostCount").asInt()).isGreaterThanOrEqualTo(2);
        assertThat(data.path("metrics").path("radarDimensions").size()).isEqualTo(5);
        assertThat(data.path("metrics").path("honorTags").size()).isGreaterThanOrEqualTo(2);
        assertThat(data.path("metrics").path("rankTier").asText()).isEqualTo("S+");
        assertThat(data.path("metrics").path("classPercentile").asInt()).isGreaterThanOrEqualTo(80);
        assertThat(data.path("metrics").path("monthlyTimeline").size()).isEqualTo(12);
        assertThat(data.path("metrics").path("achievements").size()).isEqualTo(8);
        assertThat(data.path("metrics").path("unlockedAchievementCount").asInt()).isGreaterThanOrEqualTo(4);
        assertThat(data.path("metrics").path("signatureStory").path("wordCount").asInt()).isGreaterThanOrEqualTo(1500);
        assertThat(data.path("metrics").path("timelineMilestones").size()).isGreaterThanOrEqualTo(3);
        assertThat(data.path("teacherQuote").asText()).contains("专业实习故事真挚详实");

        // 2. 班级进入毕业封存期(lifecycle_status=2)后，校友仍可正常查阅年度成长报告 (200)
        try {
            updateClassLifecycle(1L, 2);
            mockMvc.perform(get("/api/v1/student/annual-report/2026-2027")
                            .header("Authorization", "Bearer " + stu1Token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.metrics.scoreTotal").value(92.0))
                    .andExpect(jsonPath("$.data.classLifecycleStatus").value(2));
        } finally {
            updateClassLifecycle(1L, 1);
        }
    }

    // =========================================================================
    // 工具方法
    // =========================================================================

    private void updateClassLifecycle(long classId, int status) throws Exception {
        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("UPDATE sys_class SET lifecycle_status = " + status + " WHERE id = " + classId);
        }
    }

    private String extractAllText(XWPFDocument doc) {
        StringBuilder sb = new StringBuilder();
        for (XWPFParagraph p : doc.getParagraphs()) {
            sb.append(p.getText()).append('\n');
        }
        for (XWPFTable t : doc.getTables()) {
            for (XWPFTableRow r : t.getRows()) {
                for (XWPFTableCell c : r.getTableCells()) {
                    sb.append(c.getText()).append('\n');
                }
            }
        }
        return sb.toString();
    }

    private byte[] generateSamplePngBytes(String keySeed) {
        try {
            int hash = Math.abs(keySeed != null ? keySeed.hashCode() : 1);
            BufferedImage img = new BufferedImage(100, 75, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            g.setColor(new Color(40 + (hash % 140), 70 + ((hash / 7) % 140), 120 + ((hash / 13) % 100)));
            g.fillRect(0, 0, 100, 75);
            g.dispose();
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(img, "png", baos);
            return baos.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private void executeSqlFileIntoH2(String fileName) throws Exception {
        Path sqlPath = Path.of("..", "sql", fileName).normalize();
        if (!Files.exists(sqlPath)) {
            sqlPath = Path.of("sql", fileName).normalize();
        }
        String raw = Files.readString(sqlPath, StandardCharsets.UTF_8);
        String cleaned = raw
                .replaceAll("(?m)^--.*$", "")
                .replaceAll("(?i)SET\\s+NAMES\\s+[^;]+;", "")
                .replaceAll("(?i)CREATE\\s+DATABASE[^;]+;", "")
                .replaceAll("(?i)USE\\s+`?sdupsl_labor`?;", "")
                .replaceAll("(?i)ENGINE\\s*=\\s*InnoDB[^;]*", "")
                .replaceAll("(?i)\\bJSON\\b", "LONGTEXT");

        // H2 索引名在 schema 内全局唯一，规避与其它表的同名索引冲突
        if (fileName.contains("V2__")) {
            cleaned = cleaned.replace("`idx_class_sem`", "`idx_prac_log_class_sem`");
        }
        if (fileName.contains("V4__")) {
            // edu_resource 与 disc_topic 在 MySQL 均定义 idx_teacher_sem，H2 中区分第二个索引名
            int firstIdx = cleaned.indexOf("`idx_teacher_sem`");
            if (firstIdx >= 0) {
                int secondIdx = cleaned.indexOf("`idx_teacher_sem`", firstIdx + 1);
                if (secondIdx >= 0) {
                    cleaned = cleaned.substring(0, secondIdx)
                            + "`idx_disc_topic_teacher_sem`"
                            + cleaned.substring(secondIdx + "`idx_teacher_sem`".length());
                }
            }
        }

        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            for (String s : cleaned.split(";")) {
                String trimmed = s.trim();
                if (!trimmed.isEmpty()) {
                    stmt.execute(trimmed);
                }
            }
        }
    }
}
