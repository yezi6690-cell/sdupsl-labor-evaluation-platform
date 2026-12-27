package cn.edu.sdupsl.labor.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.edu.sdupsl.labor.common.api.ApiResponse;
import cn.edu.sdupsl.labor.service.MinioFileService;
import cn.edu.sdupsl.labor.vo.file.FileUploadResultVO;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/files")
public class SdupslStorageFileController {

    private final MinioFileService storageSvc;

    public SdupslStorageFileController(MinioFileService storageSvc) {
        this.storageSvc = storageSvc;
    }

    @SaCheckLogin
    @PostMapping("/upload")
    public ApiResponse<FileUploadResultVO> uploadAsset(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "bizType", defaultValue = "practice_img") String bizType) {
        return ApiResponse.ok(storageSvc.uploadFile(file, bizType));
    }
}
