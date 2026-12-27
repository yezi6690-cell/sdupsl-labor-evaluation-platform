package cn.edu.sdupsl.labor.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import cn.edu.sdupsl.labor.common.api.ApiResponse;
import cn.edu.sdupsl.labor.dto.handbook.HandbookDraftSaveRequest;
import cn.edu.sdupsl.labor.dto.handbook.HandbookGradeRequest;
import cn.edu.sdupsl.labor.dto.handbook.HandbookReturnRequest;
import cn.edu.sdupsl.labor.dto.handbook.ImportLogToHandbookRequest;
import cn.edu.sdupsl.labor.security.annotation.CheckClassActive;
import cn.edu.sdupsl.labor.service.AdminOrgService;
import cn.edu.sdupsl.labor.service.ChinesePunctuationNormalizer;
import cn.edu.sdupsl.labor.service.HandbookExportService;
import cn.edu.sdupsl.labor.service.HandbookGradingService;
import cn.edu.sdupsl.labor.service.HandbookService;
import cn.edu.sdupsl.labor.vo.handbook.ExportDocxResultVO;
import cn.edu.sdupsl.labor.vo.handbook.HandbookDetailVO;
import cn.edu.sdupsl.labor.vo.handbook.TeacherHandbookListVO;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
public class SdupslHandbookController {

    private final HandbookService handbookSvc;
    private final HandbookExportService exportSvc;
    private final HandbookGradingService gradingSvc;
    private final ChinesePunctuationNormalizer normalizer;
    private final AdminOrgService orgSvc;

    public SdupslHandbookController(
            HandbookService handbookSvc,
            HandbookExportService exportSvc,
            HandbookGradingService gradingSvc,
            ChinesePunctuationNormalizer normalizer,
            AdminOrgService orgSvc) {
        this.handbookSvc = handbookSvc;
        this.exportSvc = exportSvc;
        this.gradingSvc = gradingSvc;
        this.normalizer = normalizer;
        this.orgSvc = orgSvc;
    }

    // =========================================================================
    // 1. 学生端《劳动修养评价手册》工作台接口 (/api/v1/student/handbooks/**)
    // =========================================================================

    @SaCheckRole("STUDENT")
    @GetMapping("/api/v1/student/handbooks/{semesterCode}")
    public ApiResponse<HandbookDetailVO> fetchMyHandbook(@PathVariable String semesterCode) {
        return ApiResponse.ok(handbookSvc.getStudentHandbook(semesterCode));
    }

    @SaCheckRole("STUDENT")
    @CheckClassActive
    @PutMapping("/api/v1/student/handbooks/{semesterCode}/draft")
    public ApiResponse<HandbookDetailVO> saveHandbookDraft(
            @PathVariable String semesterCode,
            @RequestBody HandbookDraftSaveRequest body) {
        return ApiResponse.ok("草稿已保存", handbookSvc.saveDraft(semesterCode, body));
    }

    @SaCheckRole("STUDENT")
    @CheckClassActive
    @PostMapping("/api/v1/student/handbooks/{semesterCode}/import-log")
    public ApiResponse<HandbookDetailVO> importFromPracticeLog(
            @PathVariable String semesterCode,
            @Valid @RequestBody ImportLogToHandbookRequest body) {
        return ApiResponse.ok("已从平时实践记录库载入", handbookSvc.importFromDailyLog(semesterCode, body));
    }

    @SaCheckLogin
    @PostMapping("/api/v1/student/handbooks/normalize-punctuation")
    public ApiResponse<Map<String, Object>> normalizeChinesePunctuation(@RequestBody Map<String, String> body) {
        String raw = body.getOrDefault("text", "");
        String normalized = normalizer.normalize(raw);
        List<String> issues = normalizer.detectHalfWidthViolations(normalized);
        return ApiResponse.ok(Map.of(
                "normalizedText", normalized,
                "remainingIssues", issues
        ));
    }

    @SaCheckRole("STUDENT")
    @CheckClassActive
    @PostMapping("/api/v1/student/handbooks/{semesterCode}/submit")
    public ApiResponse<HandbookDetailVO> submitForReview(@PathVariable String semesterCode) {
        return ApiResponse.ok("手册已通过全部规范校验并提交教师批阅", handbookSvc.submitHandbook(semesterCode));
    }

    @SaCheckRole("STUDENT")
    @CheckClassActive
    @PostMapping("/api/v1/student/handbooks/{semesterCode}/withdraw")
    public ApiResponse<HandbookDetailVO> withdrawToDraft(@PathVariable String semesterCode) {
        return ApiResponse.ok("已撤回为草稿，可继续编辑润色", handbookSvc.withdrawHandbook(semesterCode));
    }

    // =========================================================================
    // 2. 标准 Word (.docx) 导出与下载（学生/教师/管理员，允许毕业封存期只读导出）
    // =========================================================================

    @SaCheckLogin
    @PostMapping("/api/v1/handbooks/{id}/export-docx")
    public ApiResponse<ExportDocxResultVO> exportStandardDocx(@PathVariable Long id) {
        return ApiResponse.ok(exportSvc.exportDocx(id));
    }

    @SaCheckLogin
    @GetMapping("/api/v1/handbooks/{id}/download-docx")
    public void downloadStandardDocx(@PathVariable Long id, HttpServletResponse response) throws IOException {
        HandbookExportService.DownloadableDocx downloadable = exportSvc.downloadDocx(id);
        String encoded = URLEncoder.encode(downloadable.fileName(), StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType(HandbookExportService.DOCX_CONTENT_TYPE);
        response.setCharacterEncoding("utf-8");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encoded);
        response.setHeader("X-Handbook-Cache-Hit", String.valueOf(downloadable.meta().isCacheHit()));
        response.setHeader("X-Handbook-Docx-Sha256", downloadable.meta().getDocxSha256());
        response.getOutputStream().write(downloadable.bytes());
        response.getOutputStream().flush();
    }

    // =========================================================================
    // 3. 教师端班级评价手册进度台与只读详情 (/api/v1/teacher/handbooks/**)
    // =========================================================================

    @SaCheckRole(value = {"TEACHER", "ADMIN"}, mode = SaMode.OR)
    @GetMapping("/api/v1/teacher/handbooks")
    public ApiResponse<TeacherHandbookListVO> queryClassHandbooks(
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) String semesterCode,
            @RequestParam(required = false) Integer submitStatus,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "15") long size) {
        String targetSem = StringUtils.hasText(semesterCode) ? semesterCode.trim() : orgSvc.getCurrentSemesterCode();
        return ApiResponse.ok(handbookSvc.pageTeacherHandbooks(classId, targetSem, submitStatus, keyword, page, size));
    }

    @SaCheckRole(value = {"TEACHER", "ADMIN"}, mode = SaMode.OR)
    @GetMapping("/api/v1/teacher/handbooks/{id}")
    public ApiResponse<HandbookDetailVO> inspectHandbookDetail(@PathVariable Long id) {
        return ApiResponse.ok(handbookSvc.getAuthorizedHandbookDetail(id));
    }

    @SaCheckRole(value = {"TEACHER", "ADMIN"}, mode = SaMode.OR)
    @PostMapping("/api/v1/teacher/handbooks/{id}/grade")
    public ApiResponse<HandbookDetailVO> gradeStudentHandbook(
            @PathVariable Long id,
            @Valid @RequestBody HandbookGradeRequest body) {
        return ApiResponse.ok("评分已保存并同步归档", gradingSvc.gradeHandbook(id, body));
    }

    @SaCheckRole(value = {"TEACHER", "ADMIN"}, mode = SaMode.OR)
    @PostMapping("/api/v1/teacher/handbooks/{id}/return")
    public ApiResponse<HandbookDetailVO> returnStudentHandbook(
            @PathVariable Long id,
            @Valid @RequestBody HandbookReturnRequest body) {
        return ApiResponse.ok("手册已退回，学生可重新编辑提交", gradingSvc.returnHandbook(id, body));
    }

    @SaCheckRole(value = {"TEACHER", "ADMIN"}, mode = SaMode.OR)
    @GetMapping("/api/v1/teacher/classes/{classId}/batch-export-zip")
    public void exportClassHandbooksZip(
            @PathVariable Long classId,
            @RequestParam(required = false) String semesterCode,
            HttpServletResponse response) throws IOException {
        String targetSem = StringUtils.hasText(semesterCode) ? semesterCode.trim() : orgSvc.getCurrentSemesterCode();
        HandbookGradingService.BatchZipMeta meta = gradingSvc.resolveBatchExportMeta(classId, targetSem);
        String encoded = URLEncoder.encode(meta.zipFileName(), StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("application/zip");
        response.setCharacterEncoding("utf-8");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encoded);
        gradingSvc.writeClassBatchExportZip(classId, targetSem, response.getOutputStream());
        response.flushBuffer();
    }
}
