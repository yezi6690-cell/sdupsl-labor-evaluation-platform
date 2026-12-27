package cn.edu.sdupsl.labor.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import cn.edu.sdupsl.labor.common.api.ApiResponse;
import cn.edu.sdupsl.labor.common.api.PageResponse;
import cn.edu.sdupsl.labor.service.AdminOrgService;
import cn.edu.sdupsl.labor.service.TeacherRosterService;
import cn.edu.sdupsl.labor.vo.teacher.StudentRosterVO;
import cn.edu.sdupsl.labor.vo.teacher.TeacherClassVO;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/teacher")
@SaCheckRole(value = {"TEACHER", "ADMIN"}, mode = SaMode.OR)
public class SdupslTeacherRosterController {

    private final TeacherRosterService rosterSvc;
    private final AdminOrgService orgSvc;

    public SdupslTeacherRosterController(TeacherRosterService rosterSvc, AdminOrgService orgSvc) {
        this.rosterSvc = rosterSvc;
        this.orgSvc = orgSvc;
    }

    @GetMapping("/my-classes")
    public ApiResponse<List<TeacherClassVO>> queryMyBoundClasses(
            @RequestParam(required = false) String semesterCode) {
        String targetSem = StringUtils.hasText(semesterCode) ? semesterCode.trim() : orgSvc.getCurrentSemesterCode();
        return ApiResponse.ok(rosterSvc.listMyClasses(targetSem));
    }

    @GetMapping("/classes/{classId}/students")
    public ApiResponse<PageResponse<StudentRosterVO>> queryClassRoster(
            @PathVariable Long classId,
            @RequestParam(required = false) String semesterCode,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size,
            @RequestParam(required = false) String keyword) {
        String targetSem = StringUtils.hasText(semesterCode) ? semesterCode.trim() : orgSvc.getCurrentSemesterCode();
        return ApiResponse.ok(rosterSvc.pageClassStudents(classId, targetSem, page, size, keyword));
    }
}
