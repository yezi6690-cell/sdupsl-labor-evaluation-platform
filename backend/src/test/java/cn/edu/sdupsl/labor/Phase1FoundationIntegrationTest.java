package cn.edu.sdupsl.labor;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.dao.SaTokenDaoDefaultImpl;
import cn.edu.sdupsl.labor.dto.excel.StudentExcelRow;
import cn.edu.sdupsl.labor.dto.excel.TeacherBindExcelRow;
import cn.idev.excel.FastExcel;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.minio.MinioClient;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.sql.DataSource;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class Phase1FoundationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DataSource dataSource;

    @MockBean
    private MinioClient minioClient;

    private static boolean schemaLoaded = false;

    @BeforeEach
    void setUpTestEnv() throws Exception {
        // 测试环境下切换 Sa-Token 为内存会话存储，确保无外部 Redis 依赖亦可完整验证会话级班级权限隔离
        if (!(SaManager.getSaTokenDao() instanceof SaTokenDaoDefaultImpl)) {
            SaManager.setSaTokenDao(new SaTokenDaoDefaultImpl());
        }
        if (!schemaLoaded) {
            loadFoundationSqlIntoH2();
            schemaLoaded = true;
        }
    }

    private void loadFoundationSqlIntoH2() throws Exception {
        Path sqlPath = Path.of(System.getProperty("user.dir")).resolve("../sql/V1__init_foundation.sql").normalize();
        if (!Files.exists(sqlPath)) {
            sqlPath = Path.of(System.getProperty("user.dir")).resolve("sql/V1__init_foundation.sql").normalize();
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
                    .replaceAll("(?i)ENGINE=InnoDB[^;]*", "");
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

    private String loginAndGetBearerToken(String username, String password) throws Exception {
        String body = objectMapper.writeValueAsString(
                java.util.Map.of("username", username, "password", password)
        );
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
    @DisplayName("测试1：验证教师 T2026001 访问本人绑定的法学1班返回 200，越权访问李老师的民商法1班严格返回 403")
    void shouldEnforceTeacherClassScopeIsolation() throws Exception {
        String zhangToken = loginAndGetBearerToken("T2026001", "Teacher@123");

        // 1. 查询张老师本人授课班级：应仅返回法学1班(id=1)与法学2班(id=2)，绝不包含民商法1班(id=3)
        mockMvc.perform(get("/api/v1/teacher/my-classes")
                        .header("Authorization", zhangToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].className").value("2024级法学1班"))
                .andExpect(jsonPath("$.data[1].className").value("2024级法学2班"));

        // 2. 访问本人绑定的法学1班（classId=1）学生花名册 -> 返回 HTTP 200 且包含 2 名法学1班学生
        mockMvc.perform(get("/api/v1/teacher/classes/1/students")
                        .header("Authorization", zhangToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records[0].username").value("2024010101"));

        // 3. 尝试传入李老师绑定的民商法1班（classId=3） -> 严格触发 403 越权拦截
        mockMvc.perform(get("/api/v1/teacher/classes/3/students")
                        .header("Authorization", zhangToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        // 4. 查询张老师未绑定任何班级的历史学期（2025-2026-2） -> 安全返回空集合 []，绝不退化为查全表
        mockMvc.perform(get("/api/v1/teacher/my-classes")
                        .param("semesterCode", "2025-2026-2")
                        .header("Authorization", zhangToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    @Order(2)
    @DisplayName("测试2：验证班级创建与更新时 archive_expire_date 自动等于 graduation_date + 3年，并验证归档只读保护")
    void shouldAutoCalculateArchiveExpireDateAndProtectArchivedClass() throws Exception {
        String adminToken = loginAndGetBearerToken("admin", "Admin@123456");

        // 1. 新增班级：graduationDate = 2029-07-01 -> archiveExpireDate 自动计算为 2032-07-01
        String createPayload = """
                {
                  "deptId": 1,
                  "majorName": "知识产权",
                  "className": "2025级知识产权1班",
                  "enrollYear": 2025,
                  "graduationDate": "2029-07-01",
                  "lifecycleStatus": 1
                }
                """;
        MvcResult createRes = mockMvc.perform(post("/api/v1/admin/classes")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.graduationDate").value("2029-07-01"))
                .andExpect(jsonPath("$.data.archiveExpireDate").value("2032-07-01"))
                .andReturn();

        long createdClassId = objectMapper.readTree(createRes.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .path("data").path("id").asLong();

        // 2. 修改毕业日期为 2030-06-30 -> archiveExpireDate 自动更新为 2033-06-30
        String updatePayload = """
                {
                  "deptId": 1,
                  "majorName": "知识产权",
                  "className": "2025级知识产权1班",
                  "enrollYear": 2025,
                  "graduationDate": "2030-06-30",
                  "lifecycleStatus": 1
                }
                """;
        mockMvc.perform(put("/api/v1/admin/classes/" + createdClassId)
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.archiveExpireDate").value("2033-06-30"));

        // 3. 验证 @CheckClassActive 毕业归档期只读写保护：将法学1班(id=1)临时设为 2-毕业封存只读期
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

        String stuToken = loginAndGetBearerToken("2024010101", "Student@123");
        mockMvc.perform(put("/api/v1/auth/profile")
                        .header("Authorization", stuToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"15600009999\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("当前班级档案已毕业封存，仅支持只读查阅与下载"));

        // 恢复法学1班为 1-在校活跃期
        String unfreezeClass1 = freezeClass1.replace("\"lifecycleStatus\": 2", "\"lifecycleStatus\": 1");
        mockMvc.perform(put("/api/v1/admin/classes/1")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(unfreezeClass1))
                .andExpect(status().isOk());
    }

    @Test
    @Order(3)
    @DisplayName("测试3：验证 FastExcel 学生与教师多班级绑定导入解析、初始密码规则及重复/错误行报告逻辑")
    void shouldImportStudentsAndTeacherBindingsWithDetailedErrorReport() throws Exception {
        String adminToken = loginAndGetBearerToken("admin", "Admin@123456");

        // 1. 验证标准导入模板下载
        MvcResult tplRes = mockMvc.perform(get("/api/v1/admin/org/template")
                        .param("type", "STUDENT")
                        .header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(tplRes.getResponse().getContentAsByteArray().length).isGreaterThan(1000);

        // 2. 构造学生批量导入 Excel（含：1条新增学生、1条文件内重复学号、1条不存在学院、1条已存在学号跳过）
        List<StudentExcelRow> stuRows = List.of(
                new StudentExcelRow("2024010188", "韩立新", "法学院", "法学", "2024级法学1班", "2024", "2028-07-01", "13700001188"),
                new StudentExcelRow("2024010188", "韩立新重复", "法学院", "法学", "2024级法学1班", "2024", "2028-07-01", "13700001189"),
                new StudentExcelRow("2024990001", "错误学院生", "不存在的星际学院", "法学", "2024级法学1班", "2024", "2028-07-01", "13700001190"),
                new StudentExcelRow("2024010101", "王明远已存在", "法学院", "法学", "2024级法学1班", "2024", "2028-07-01", "15605310101")
        );
        ByteArrayOutputStream stuOut = new ByteArrayOutputStream();
        FastExcel.write(stuOut, StudentExcelRow.class).sheet("学生名单").doWrite(stuRows);

        MockMultipartFile stuFile = new MockMultipartFile(
                "file", "students.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                stuOut.toByteArray()
        );

        // overwriteExisting=false 时：仅第1条成功，其余3条精确落入 errorRows
        mockMvc.perform(multipart("/api/v1/admin/org/import-students")
                        .file(stuFile)
                        .param("overwriteExisting", "false")
                        .header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.totalCount").value(4))
                .andExpect(jsonPath("$.data.successCount").value(1))
                .andExpect(jsonPath("$.data.failCount").value(3))
                .andExpect(jsonPath("$.data.errorRows.length()").value(3))
                .andExpect(jsonPath("$.data.errorRows[0].rowNum").value(3))
                .andExpect(jsonPath("$.data.errorRows[0].username").value("2024010188"))
                .andExpect(jsonPath("$.data.errorRows[1].rowNum").value(4))
                .andExpect(jsonPath("$.data.errorRows[2].rowNum").value(5));

        // 验证新导入的学生初始密码为学号后6位（"10188" -> 2024010188 后6位为 "010188"）且可正常登录
        String newStuToken = loginAndGetBearerToken("2024010188", "010188");
        assertThat(newStuToken).startsWith("Bearer ");

        // 3. 构造教师及多班级授课绑定导入 Excel（含中英文逗号混合分隔2个班级 + 1条不存在班级错误行）
        List<TeacherBindExcelRow> teacherRows = List.of(
                new TeacherBindExcelRow("T2026088", "周教授", "法学院", "13905310088",
                        "2026-2027-1", "2024级法学1班，2024级民商法1班"),
                new TeacherBindExcelRow("T2026099", "吴讲师", "法学院", "13905310099",
                        "2026-2027-1", "2024级法学1班,2024级不存在99班")
        );
        ByteArrayOutputStream teacherOut = new ByteArrayOutputStream();
        FastExcel.write(teacherOut, TeacherBindExcelRow.class).sheet("教师绑定").doWrite(teacherRows);

        MockMultipartFile teacherFile = new MockMultipartFile(
                "file", "teacher_bindings.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                teacherOut.toByteArray()
        );

        mockMvc.perform(multipart("/api/v1/admin/org/import-teacher-bindings")
                        .file(teacherFile)
                        .header("Authorization", adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.totalCount").value(2))
                .andExpect(jsonPath("$.data.successCount").value(1))
                .andExpect(jsonPath("$.data.failCount").value(1))
                .andExpect(jsonPath("$.data.errorRows[0].rowNum").value(3))
                .andExpect(jsonPath("$.data.errorRows[0].username").value("T2026099"));

        // 验证新导入的周教授 T2026088 登录并拥有跨院2个班级的访问权限，但访问未绑定的法学2班(id=2)仍返回 403
        String zhouToken = loginAndGetBearerToken("T2026088", "Teacher@123");
        mockMvc.perform(get("/api/v1/teacher/my-classes")
                        .header("Authorization", zhouToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        mockMvc.perform(get("/api/v1/teacher/classes/3/students")
                        .header("Authorization", zhouToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(get("/api/v1/teacher/classes/2/students")
                        .header("Authorization", zhouToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
    }
}
