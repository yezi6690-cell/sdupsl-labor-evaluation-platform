package cn.edu.sdupsl.labor.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.edu.sdupsl.labor.common.api.ApiResponse;
import cn.edu.sdupsl.labor.common.exception.BusinessException;
import cn.edu.sdupsl.labor.service.ExcelOrgImportService;
import cn.edu.sdupsl.labor.vo.excel.ExcelImportReportVO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/v1/admin/org")
@SaCheckRole("ADMIN")
public class SdupslAdminOrgExcelController {

    private final ExcelOrgImportService excelImportSvc;

    public SdupslAdminOrgExcelController(ExcelOrgImportService excelImportSvc) {
        this.excelImportSvc = excelImportSvc;
    }

    @GetMapping("/template")
    public void downloadStandardTemplate(@RequestParam String type, HttpServletResponse response) throws IOException {
        String filename = "STUDENT".equalsIgnoreCase(type)
                ? "山东政法学院_学生批量导入模板.xlsx"
                : "山东政法学院_教师及授课班级绑定导入模板.xlsx";
        String encodedName = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encodedName);
        excelImportSvc.writeTemplate(type, response.getOutputStream());
    }

    @PostMapping("/import-students")
    public ApiResponse<ExcelImportReportVO> batchImportStudents(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "true") boolean overwriteExisting) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请上传有效的学生名单 .xlsx 文件");
        }
        return ApiResponse.ok(excelImportSvc.importStudents(file.getInputStream(), overwriteExisting));
    }

    @PostMapping("/import-teacher-bindings")
    public ApiResponse<ExcelImportReportVO> batchImportTeacherBindings(
            @RequestParam("file") MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请上传有效的教师授课班级绑定 .xlsx 文件");
        }
        return ApiResponse.ok(excelImportSvc.importTeacherBindings(file.getInputStream()));
    }
}
