package cn.edu.sdupsl.labor.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import cn.edu.sdupsl.labor.common.api.ApiResponse;
import cn.edu.sdupsl.labor.dto.resource.ResourceSaveRequest;
import cn.edu.sdupsl.labor.service.CourseResourceService;
import cn.edu.sdupsl.labor.vo.resource.CourseResourceVO;
import cn.edu.sdupsl.labor.vo.resource.ResourceProgressVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class SdupslCourseResourceController {

    private final CourseResourceService resourceSvc;

    public SdupslCourseResourceController(CourseResourceService resourceSvc) {
        this.resourceSvc = resourceSvc;
    }

    // =========================================================================
    // 教师/管理员端：教学视频外链与课件文档管理
    // =========================================================================

    @SaCheckRole(value = {"TEACHER", "ADMIN"}, mode = SaMode.OR)
    @GetMapping("/api/v1/teacher/resources")
    public ApiResponse<List<CourseResourceVO>> listTeacherResources(
            @RequestParam(required = false) String semesterCode,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) String resType) {
        return ApiResponse.ok(resourceSvc.listTeacherResources(semesterCode, classId, resType));
    }

    @SaCheckRole(value = {"TEACHER", "ADMIN"}, mode = SaMode.OR)
    @PostMapping("/api/v1/teacher/resources")
    public ApiResponse<CourseResourceVO> createResource(@Valid @RequestBody ResourceSaveRequest body) {
        return ApiResponse.ok("教学资源发布成功", resourceSvc.createResource(body));
    }

    @SaCheckRole(value = {"TEACHER", "ADMIN"}, mode = SaMode.OR)
    @PutMapping("/api/v1/teacher/resources/{id}")
    public ApiResponse<CourseResourceVO> updateResource(
            @PathVariable Long id,
            @Valid @RequestBody ResourceSaveRequest body) {
        return ApiResponse.ok("教学资源已更新", resourceSvc.updateResource(id, body));
    }

    @SaCheckRole(value = {"TEACHER", "ADMIN"}, mode = SaMode.OR)
    @DeleteMapping("/api/v1/teacher/resources/{id}")
    public ApiResponse<Void> deleteResource(@PathVariable Long id) {
        resourceSvc.deleteResource(id);
        return ApiResponse.ok("教学资源已删除", null);
    }

    @SaCheckRole(value = {"TEACHER", "ADMIN"}, mode = SaMode.OR)
    @GetMapping("/api/v1/teacher/resources/{id}/progress")
    public ApiResponse<ResourceProgressVO> fetchResourceProgress(@PathVariable Long id) {
        return ApiResponse.ok(resourceSvc.getResourceProgress(id));
    }

    // =========================================================================
    // 学生端：本班教学资源查阅与学习打卡
    // =========================================================================

    @SaCheckRole("STUDENT")
    @GetMapping("/api/v1/student/resources")
    public ApiResponse<List<CourseResourceVO>> listStudentResources(
            @RequestParam(required = false) String semesterCode,
            @RequestParam(required = false) String resType) {
        return ApiResponse.ok(resourceSvc.listStudentResources(semesterCode, resType));
    }

    @SaCheckRole("STUDENT")
    @PostMapping("/api/v1/student/resources/{id}/learn")
    public ApiResponse<CourseResourceVO> recordLearnProgress(@PathVariable Long id) {
        return ApiResponse.ok("已记录学习进度", resourceSvc.recordStudentLearn(id));
    }
}
