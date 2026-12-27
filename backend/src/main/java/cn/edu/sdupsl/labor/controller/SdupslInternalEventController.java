package cn.edu.sdupsl.labor.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.edu.sdupsl.labor.common.api.ApiResponse;
import cn.edu.sdupsl.labor.common.api.PageResponse;
import cn.edu.sdupsl.labor.dto.event.InternalEventSaveRequest;
import cn.edu.sdupsl.labor.dto.event.StudentSignupRequest;
import cn.edu.sdupsl.labor.security.annotation.CheckClassActive;
import cn.edu.sdupsl.labor.service.InternalEventService;
import cn.edu.sdupsl.labor.vo.event.EventStatsVO;
import cn.edu.sdupsl.labor.vo.event.InternalEventVO;
import cn.edu.sdupsl.labor.vo.event.StudentSignupRecordVO;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
public class SdupslInternalEventController {

    private final InternalEventService eventSvc;

    public SdupslInternalEventController(InternalEventService eventSvc) {
        this.eventSvc = eventSvc;
    }

    // =========================================================================
    // 管理员端：校内内部活动发布、统计、驳回与一键 ZIP 打包 (/api/v1/admin/events/**)
    // =========================================================================

    @SaCheckRole("ADMIN")
    @GetMapping("/api/v1/admin/events")
    public ApiResponse<PageResponse<InternalEventVO>> pageAdminEvents(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "12") long size,
            @RequestParam(required = false) String semesterCode,
            @RequestParam(required = false) String laborType,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(eventSvc.pageAdminEvents(page, size, semesterCode, laborType, status, keyword));
    }

    @SaCheckRole("ADMIN")
    @PostMapping("/api/v1/admin/events")
    public ApiResponse<InternalEventVO> createEvent(@Valid @RequestBody InternalEventSaveRequest body) {
        return ApiResponse.ok(eventSvc.createEvent(body));
    }

    @SaCheckRole("ADMIN")
    @PutMapping("/api/v1/admin/events/{id}")
    public ApiResponse<InternalEventVO> editEvent(
            @PathVariable Long id,
            @Valid @RequestBody InternalEventSaveRequest body) {
        return ApiResponse.ok(eventSvc.updateEvent(id, body));
    }

    @SaCheckRole("ADMIN")
    @PutMapping("/api/v1/admin/events/{id}/status")
    public ApiResponse<Void> patchEventStatus(
            @PathVariable Long id,
            @RequestBody Map<String, Integer> body) {
        eventSvc.updateEventStatus(id, body.get("status"));
        return ApiResponse.ok();
    }

    @SaCheckRole("ADMIN")
    @DeleteMapping("/api/v1/admin/events/{id}")
    public ApiResponse<Void> removeEvent(@PathVariable Long id) {
        eventSvc.deleteEvent(id);
        return ApiResponse.ok();
    }

    @SaCheckRole("ADMIN")
    @GetMapping("/api/v1/admin/events/{id}/stats")
    public ApiResponse<EventStatsVO> queryEventStats(
            @PathVariable Long id,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) Integer signupStatus,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "15") long size) {
        return ApiResponse.ok(eventSvc.getEventStats(id, classId, signupStatus, keyword, page, size));
    }

    @SaCheckRole("ADMIN")
    @PutMapping("/api/v1/admin/events/{eventId}/signups/{signupId}/reject")
    public ApiResponse<Void> rejectStudentSignup(
            @PathVariable Long eventId,
            @PathVariable Long signupId,
            @RequestBody Map<String, String> body) {
        eventSvc.rejectSignup(eventId, signupId, body.get("rejectReason"));
        return ApiResponse.ok("已驳回该生报名并释放活动名额", null);
    }

    @SaCheckRole("ADMIN")
    @GetMapping("/api/v1/admin/events/{id}/export-zip")
    public void downloadEventZip(@PathVariable Long id, HttpServletResponse response) throws IOException {
        String filename = eventSvc.getEventZipFilename(id);
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("application/zip");
        response.setCharacterEncoding("utf-8");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encoded);
        eventSvc.exportEventZip(id, response.getOutputStream());
    }

    // =========================================================================
    // 学生端：可见活动浏览、防超卖报名、取消报名与我的报名 (/api/v1/student/events/**)
    // =========================================================================

    @SaCheckRole("STUDENT")
    @GetMapping("/api/v1/student/events")
    public ApiResponse<List<InternalEventVO>> listStudentEvents(
            @RequestParam(required = false) String semesterCode,
            @RequestParam(required = false) String laborType,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(eventSvc.listVisibleEventsForStudent(semesterCode, laborType, keyword));
    }

    @SaCheckRole("STUDENT")
    @CheckClassActive
    @PostMapping("/api/v1/student/events/{id}/signup")
    public ApiResponse<StudentSignupRecordVO> submitSignup(
            @PathVariable Long id,
            @Valid @RequestBody StudentSignupRequest body) {
        return ApiResponse.ok("报名成功", eventSvc.signupEvent(id, body));
    }

    @SaCheckRole("STUDENT")
    @CheckClassActive
    @PostMapping("/api/v1/student/events/{id}/cancel")
    public ApiResponse<Void> cancelMySignup(@PathVariable Long id) {
        eventSvc.cancelSignup(id);
        return ApiResponse.ok("已取消报名并释放名额", null);
    }

    @SaCheckRole("STUDENT")
    @GetMapping("/api/v1/student/events/my-signups")
    public ApiResponse<List<StudentSignupRecordVO>> queryMySignups() {
        return ApiResponse.ok(eventSvc.listMySignups());
    }
}
