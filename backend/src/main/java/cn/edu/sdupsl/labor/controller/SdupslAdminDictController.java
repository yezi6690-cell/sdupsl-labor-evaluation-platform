package cn.edu.sdupsl.labor.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.edu.sdupsl.labor.common.api.ApiResponse;
import cn.edu.sdupsl.labor.common.api.PageResponse;
import cn.edu.sdupsl.labor.dto.admin.*;
import cn.edu.sdupsl.labor.entity.SysDepartment;
import cn.edu.sdupsl.labor.entity.SysSemester;
import cn.edu.sdupsl.labor.entity.SysUser;
import cn.edu.sdupsl.labor.service.AdminOrgService;
import cn.edu.sdupsl.labor.vo.admin.ClassVO;
import cn.edu.sdupsl.labor.vo.admin.UserVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@SaCheckRole("ADMIN")
public class SdupslAdminDictController {

    private final AdminOrgService orgSvc;

    public SdupslAdminDictController(AdminOrgService orgSvc) {
        this.orgSvc = orgSvc;
    }

    // --- 二级学院 CRUD ---
    @GetMapping("/departments")
    public ApiResponse<List<SysDepartment>> queryDepts(@RequestParam(required = false) String keyword) {
        return ApiResponse.ok(orgSvc.listDepartments(keyword));
    }

    @PostMapping("/departments")
    public ApiResponse<SysDepartment> addDept(@Valid @RequestBody DepartmentSaveRequest body) {
        return ApiResponse.ok(orgSvc.createDepartment(body));
    }

    @PutMapping("/departments/{id}")
    public ApiResponse<SysDepartment> editDept(@PathVariable Long id, @Valid @RequestBody DepartmentSaveRequest body) {
        return ApiResponse.ok(orgSvc.updateDepartment(id, body));
    }

    @DeleteMapping("/departments/{id}")
    public ApiResponse<Void> removeDept(@PathVariable Long id) {
        orgSvc.deleteDepartment(id);
        return ApiResponse.ok();
    }

    // --- 学年学期 CRUD 与当前激活切换 ---
    @GetMapping("/semesters")
    public ApiResponse<List<SysSemester>> querySemesters() {
        return ApiResponse.ok(orgSvc.listSemesters());
    }

    @PostMapping("/semesters")
    public ApiResponse<SysSemester> addSemester(@Valid @RequestBody SemesterSaveRequest body) {
        return ApiResponse.ok(orgSvc.createSemester(body));
    }

    @PutMapping("/semesters/{id}")
    public ApiResponse<SysSemester> editSemester(@PathVariable Long id, @Valid @RequestBody SemesterSaveRequest body) {
        return ApiResponse.ok(orgSvc.updateSemester(id, body));
    }

    @PutMapping("/semesters/{id}/activate")
    public ApiResponse<SysSemester> switchActiveSemester(@PathVariable Long id) {
        return ApiResponse.ok(orgSvc.activateSemester(id));
    }

    @DeleteMapping("/semesters/{id}")
    public ApiResponse<Void> removeSemester(@PathVariable Long id) {
        orgSvc.deleteSemester(id);
        return ApiResponse.ok();
    }

    // --- 行政班级与归档周期 CRUD ---
    @GetMapping("/classes")
    public ApiResponse<List<ClassVO>> queryClasses(
            @RequestParam(required = false) Long deptId,
            @RequestParam(required = false) Integer enrollYear,
            @RequestParam(required = false) Integer lifecycleStatus,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(orgSvc.listClasses(deptId, enrollYear, lifecycleStatus, keyword));
    }

    @PostMapping("/classes")
    public ApiResponse<ClassVO> addClass(@Valid @RequestBody ClassSaveRequest body) {
        return ApiResponse.ok(orgSvc.createClass(body));
    }

    @PutMapping("/classes/{id}")
    public ApiResponse<ClassVO> editClass(@PathVariable Long id, @Valid @RequestBody ClassSaveRequest body) {
        return ApiResponse.ok(orgSvc.updateClass(id, body));
    }

    @DeleteMapping("/classes/{id}")
    public ApiResponse<Void> removeClass(@PathVariable Long id) {
        orgSvc.deleteClass(id);
        return ApiResponse.ok();
    }

    // --- 师生用户管理与教师多班级可视化绑定 ---
    @GetMapping("/users")
    public ApiResponse<PageResponse<UserVO>> queryUsers(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "15") long size,
            @RequestParam(required = false) String roleType,
            @RequestParam(required = false) Long deptId,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(orgSvc.pageUsers(page, size, roleType, deptId, classId, status, keyword));
    }

    @PostMapping("/users")
    public ApiResponse<SysUser> addUser(@Valid @RequestBody UserSaveRequest body) {
        return ApiResponse.ok(orgSvc.createUser(body));
    }

    @PutMapping("/users/{id}")
    public ApiResponse<SysUser> editUser(@PathVariable Long id, @Valid @RequestBody UserSaveRequest body) {
        return ApiResponse.ok(orgSvc.updateUser(id, body));
    }

    @PutMapping("/users/{id}/status")
    public ApiResponse<Void> toggleUserStatus(@PathVariable Long id, @RequestBody Map<String, Integer> payload) {
        orgSvc.updateUserStatus(id, payload.get("status"));
        return ApiResponse.ok();
    }

    @PutMapping("/users/{id}/reset-password")
    public ApiResponse<Map<String, String>> resetInitialPwd(@PathVariable Long id) {
        String resetPwd = orgSvc.resetUserPassword(id);
        return ApiResponse.ok("已重置为初始密码", Map.of("initialPassword", resetPwd));
    }

    @GetMapping("/teachers/{teacherId}/classes")
    public ApiResponse<List<Long>> getTeacherBindings(
            @PathVariable Long teacherId,
            @RequestParam(required = false) String semesterCode) {
        return ApiResponse.ok(orgSvc.getTeacherBoundClassIds(teacherId, semesterCode));
    }

    @PutMapping("/teachers/{teacherId}/classes")
    public ApiResponse<List<Long>> saveTeacherBindings(
            @PathVariable Long teacherId,
            @Valid @RequestBody TeacherClassBindRequest body) {
        return ApiResponse.ok(orgSvc.updateTeacherClasses(teacherId, body));
    }
}
