package cn.edu.sdupsl.labor.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.edu.sdupsl.labor.common.api.ApiResponse;
import cn.edu.sdupsl.labor.service.AnnualReportService;
import cn.edu.sdupsl.labor.vo.report.AnnualReportVO;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 第四阶段（M4）学生专属年度劳动成长总结报告接口。
 * 不挂载 @CheckClassActive，毕业 3 年内封存校友仍可正常查看与生成历史学年报告。
 */
@RestController
@RequestMapping("/api/v1/student/annual-report")
public class SdupslAnnualReportController {

    private final AnnualReportService reportSvc;

    public SdupslAnnualReportController(AnnualReportService reportSvc) {
        this.reportSvc = reportSvc;
    }

    @SaCheckRole("STUDENT")
    @GetMapping("/{academicYear}")
    public ApiResponse<AnnualReportVO> fetchAnnualReport(@PathVariable String academicYear) {
        return ApiResponse.ok(reportSvc.getAnnualReport(academicYear));
    }

    @SaCheckRole("STUDENT")
    @PostMapping("/{academicYear}/generate")
    public ApiResponse<AnnualReportVO> generateAnnualReport(@PathVariable String academicYear) {
        return ApiResponse.ok("年度劳动成长总结报告已生成", reportSvc.generateAnnualReport(academicYear));
    }

    @SaCheckRole("STUDENT")
    @PutMapping("/{academicYear}/poster")
    public ApiResponse<AnnualReportVO> saveAnnualReportPoster(
            @PathVariable String academicYear,
            @RequestBody Map<String, String> body) {
        String posterUrl = body != null ? body.get("posterImgUrl") : null;
        return ApiResponse.ok("年度分享海报已归档保存", reportSvc.savePosterUrl(academicYear, posterUrl));
    }
}
