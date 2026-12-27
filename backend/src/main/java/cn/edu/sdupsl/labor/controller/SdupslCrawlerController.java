package cn.edu.sdupsl.labor.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.annotation.SaCheckRole;
import cn.edu.sdupsl.labor.common.api.ApiResponse;
import cn.edu.sdupsl.labor.common.api.PageResponse;
import cn.edu.sdupsl.labor.dto.crawler.CrawlActivitySaveRequest;
import cn.edu.sdupsl.labor.dto.crawler.CrawlSourceSaveRequest;
import cn.edu.sdupsl.labor.entity.ActCrawlActivity;
import cn.edu.sdupsl.labor.entity.ActCrawlSource;
import cn.edu.sdupsl.labor.service.ActivityCrawlerService;
import cn.edu.sdupsl.labor.vo.crawler.CrawlTriggerReportVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class SdupslCrawlerController {

    private final ActivityCrawlerService crawlerSvc;

    public SdupslCrawlerController(ActivityCrawlerService crawlerSvc) {
        this.crawlerSvc = crawlerSvc;
    }

    // --- 全员公开官网活动浏览 ---
    @SaCheckLogin
    @GetMapping("/api/v1/activities/crawled")
    public ApiResponse<PageResponse<ActCrawlActivity>> browsePublicNotices(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "12") long size,
            @RequestParam(required = false) String sourceDept,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(crawlerSvc.pagePublicActivities(page, size, sourceDept, keyword));
    }

    @SaCheckLogin
    @GetMapping("/api/v1/activities/crawled/depts")
    public ApiResponse<List<String>> listNoticeDepts() {
        return ApiResponse.ok(crawlerSvc.listPublicSourceDepts());
    }

    // --- 管理员爬虫源管理与立即抓取 ---
    @SaCheckRole("ADMIN")
    @GetMapping("/api/v1/admin/crawler/sources")
    public ApiResponse<List<ActCrawlSource>> querySources() {
        return ApiResponse.ok(crawlerSvc.listSources());
    }

    @SaCheckRole("ADMIN")
    @PostMapping("/api/v1/admin/crawler/sources")
    public ApiResponse<ActCrawlSource> addSource(@Valid @RequestBody CrawlSourceSaveRequest body) {
        return ApiResponse.ok(crawlerSvc.createSource(body));
    }

    @SaCheckRole("ADMIN")
    @PutMapping("/api/v1/admin/crawler/sources/{id}")
    public ApiResponse<ActCrawlSource> editSource(
            @PathVariable Long id,
            @Valid @RequestBody CrawlSourceSaveRequest body) {
        return ApiResponse.ok(crawlerSvc.updateSource(id, body));
    }

    @SaCheckRole("ADMIN")
    @DeleteMapping("/api/v1/admin/crawler/sources/{id}")
    public ApiResponse<Void> removeSource(@PathVariable Long id) {
        crawlerSvc.deleteSource(id);
        return ApiResponse.ok();
    }

    @SaCheckRole("ADMIN")
    @PostMapping("/api/v1/admin/crawler/trigger")
    public ApiResponse<CrawlTriggerReportVO> triggerNow(
            @RequestParam(required = false) Long sourceId,
            @RequestBody(required = false) Map<String, Long> body) {
        Long targetId = sourceId != null ? sourceId : (body != null ? body.get("sourceId") : null);
        return ApiResponse.ok(crawlerSvc.triggerCrawl(targetId));
    }

    // --- 管理员公开活动审核库 CRUD ---
    @SaCheckRole("ADMIN")
    @GetMapping("/api/v1/admin/crawler/activities")
    public ApiResponse<PageResponse<ActCrawlActivity>> queryAdminActivities(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "12") long size,
            @RequestParam(required = false) Integer auditStatus,
            @RequestParam(required = false) String sourceDept,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(crawlerSvc.pageAdminActivities(page, size, auditStatus, sourceDept, keyword));
    }

    @SaCheckRole("ADMIN")
    @PostMapping("/api/v1/admin/crawler/activities")
    public ApiResponse<ActCrawlActivity> manualAddActivity(@Valid @RequestBody CrawlActivitySaveRequest body) {
        return ApiResponse.ok(crawlerSvc.createManualActivity(body));
    }

    @SaCheckRole("ADMIN")
    @PutMapping("/api/v1/admin/crawler/activities/{id}")
    public ApiResponse<ActCrawlActivity> editCrawledActivity(
            @PathVariable Long id,
            @Valid @RequestBody CrawlActivitySaveRequest body) {
        return ApiResponse.ok(crawlerSvc.updateActivity(id, body));
    }

    @SaCheckRole("ADMIN")
    @PutMapping("/api/v1/admin/crawler/activities/{id}/flags")
    public ApiResponse<ActCrawlActivity> patchFlags(
            @PathVariable Long id,
            @RequestBody Map<String, Integer> body) {
        return ApiResponse.ok(crawlerSvc.patchActivityFlags(id, body.get("auditStatus"), body.get("isPinned")));
    }

    @SaCheckRole("ADMIN")
    @DeleteMapping("/api/v1/admin/crawler/activities/{id}")
    public ApiResponse<Void> removeCrawledActivity(@PathVariable Long id) {
        crawlerSvc.deleteActivity(id);
        return ApiResponse.ok();
    }
}
