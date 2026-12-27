package cn.edu.sdupsl.labor.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import cn.edu.sdupsl.labor.common.api.ApiResponse;
import cn.edu.sdupsl.labor.dto.log.PracticeLogSaveRequest;
import cn.edu.sdupsl.labor.dto.log.StageAppendRequest;
import cn.edu.sdupsl.labor.security.annotation.CheckClassActive;
import cn.edu.sdupsl.labor.service.AdminOrgService;
import cn.edu.sdupsl.labor.service.PracticeLogService;
import cn.edu.sdupsl.labor.vo.log.PracticeLogVO;
import cn.edu.sdupsl.labor.vo.log.StudentLogOverviewVO;
import cn.edu.sdupsl.labor.vo.log.TeacherLogOverviewVO;
import jakarta.validation.Valid;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

@RestController
public class SdupslPracticeLogController {

    private final PracticeLogService logSvc;
    private final AdminOrgService orgSvc;

    public SdupslPracticeLogController(PracticeLogService logSvc, AdminOrgService orgSvc) {
        this.logSvc = logSvc;
        this.orgSvc = orgSvc;
    }

    // --- 学生端平时图文实践记录库 (/api/v1/student/logs/**) ---

    @SaCheckRole("STUDENT")
    @GetMapping("/api/v1/student/logs")
    public ApiResponse<StudentLogOverviewVO> queryMyLogs(
            @RequestParam(required = false) String semesterCode,
            @RequestParam(required = false) String laborType) {
        return ApiResponse.ok(logSvc.listStudentLogs(semesterCode, laborType));
    }

    @SaCheckRole("STUDENT")
    @CheckClassActive
    @PostMapping("/api/v1/student/logs")
    public ApiResponse<PracticeLogVO> createMyLog(@Valid @RequestBody PracticeLogSaveRequest body) {
        return ApiResponse.ok("实践记录已保存", logSvc.createLog(body));
    }

    @SaCheckRole("STUDENT")
    @CheckClassActive
    @PostMapping("/api/v1/student/logs/{id}/stages")
    public ApiResponse<PracticeLogVO> appendStageUpdate(
            @PathVariable Long id,
            @Valid @RequestBody StageAppendRequest body) {
        return ApiResponse.ok("阶段动态已追加", logSvc.appendStage(id, body));
    }

    @SaCheckRole("STUDENT")
    @CheckClassActive
    @PutMapping("/api/v1/student/logs/{id}")
    public ApiResponse<PracticeLogVO> editMyLog(
            @PathVariable Long id,
            @Valid @RequestBody PracticeLogSaveRequest body) {
        return ApiResponse.ok("实践记录已更新", logSvc.updateLog(id, body));
    }

    @SaCheckRole("STUDENT")
    @CheckClassActive
    @DeleteMapping("/api/v1/student/logs/{id}")
    public ApiResponse<Void> removeMyLog(@PathVariable Long id) {
        logSvc.deleteLog(id);
        return ApiResponse.ok();
    }

    // --- 教师端按所辖班级审阅学生平时实践动态 (/api/v1/teacher/logs/**) ---

    @SaCheckRole(value = {"TEACHER", "ADMIN"}, mode = SaMode.OR)
    @GetMapping("/api/v1/teacher/logs")
    public ApiResponse<TeacherLogOverviewVO> queryClassLogs(
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) String semesterCode,
            @RequestParam(required = false) String laborType,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "12") long size) {
        String targetSem = StringUtils.hasText(semesterCode) ? semesterCode.trim() : orgSvc.getCurrentSemesterCode();
        return ApiResponse.ok(logSvc.pageTeacherLogs(classId, targetSem, laborType, keyword, page, size));
    }

    @SaCheckRole(value = {"TEACHER", "ADMIN"}, mode = SaMode.OR)
    @GetMapping("/api/v1/teacher/logs/{id}")
    public ApiResponse<PracticeLogVO> queryClassLogDetail(@PathVariable Long id) {
        return ApiResponse.ok(logSvc.getTeacherLogDetail(id));
    }
}
