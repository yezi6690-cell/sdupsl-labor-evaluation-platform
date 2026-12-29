package cn.edu.sdupsl.labor.service;

import cn.edu.sdupsl.labor.common.exception.BusinessException;
import cn.edu.sdupsl.labor.config.MinioConfig;
import cn.edu.sdupsl.labor.vo.file.FileUploadResultVO;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.SetBucketPolicyArgs;
import io.minio.StatObjectArgs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class MinioFileService {

    private static final Logger log = LoggerFactory.getLogger(MinioFileService.class);

    private static final Set<String> IMAGE_EXTS = Set.of("jpg", "jpeg", "png", "webp");
    private static final Set<String> COURSEWARE_EXTS = Set.of("pdf", "doc", "docx", "ppt", "pptx", "xls", "xlsx");

    private static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024;       // 10MB
    private static final long MAX_COURSEWARE_BYTES = 50L * 1024 * 1024;  // 50MB

    private static final Pattern SAFE_BIZ_TYPE = Pattern.compile("^[a-zA-Z0-9_-]{1,32}$");
    private static final DateTimeFormatter DATE_DIR_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private static final Map<String, String> CONTENT_TYPE_MAP = Map.ofEntries(
            Map.entry("jpg", "image/jpeg"),
            Map.entry("jpeg", "image/jpeg"),
            Map.entry("png", "image/png"),
            Map.entry("webp", "image/webp"),
            Map.entry("pdf", "application/pdf"),
            Map.entry("doc", "application/msword"),
            Map.entry("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            Map.entry("ppt", "application/vnd.ms-powerpoint"),
            Map.entry("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation"),
            Map.entry("xls", "application/vnd.ms-excel"),
            Map.entry("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    );

    private final MinioClient minioClient;
    private final MinioConfig.MinioProperties minioProperties;
    private volatile boolean bucketVerified = false;

    public MinioFileService(MinioClient minioClient, MinioConfig.MinioProperties minioProperties) {
        this.minioClient = minioClient;
        this.minioProperties = minioProperties;
    }

    public FileUploadResultVO uploadFile(MultipartFile file, String bizType) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }

        String normalizedBizType = StringUtils.hasText(bizType) ? bizType.trim() : "common";
        if (!SAFE_BIZ_TYPE.matcher(normalizedBizType).matches()) {
            throw new BusinessException("bizType 参数格式不合法（仅允许字母、数字、下划线或连字符）");
        }

        String originalFilename = file.getOriginalFilename();
        String ext = extractExtension(originalFilename);
        if (!IMAGE_EXTS.contains(ext) && !COURSEWARE_EXTS.contains(ext)) {
            throw new BusinessException("不支持的文件类型[." + ext + "]，仅允许上传图片(jpg/jpeg/png/webp)或文档课件(pdf/doc/docx/ppt/pptx)");
        }

        long size = file.getSize();
        if (IMAGE_EXTS.contains(ext) && size > MAX_IMAGE_BYTES) {
            throw new BusinessException("图片文件大小不能超过 10MB");
        }
        if (COURSEWARE_EXTS.contains(ext) && size > MAX_COURSEWARE_BYTES) {
            throw new BusinessException("课件文档大小不能超过 50MB");
        }

        String bucket = minioProperties.getBucketName();
        ensureBucketReady(bucket);

        String dateFolder = LocalDate.now().format(DATE_DIR_FMT);
        String uuid = UUID.randomUUID().toString().replace("-", "");
        String objectKey = normalizedBizType + "/" + dateFolder + "/" + uuid + "." + ext;
        String contentType = CONTENT_TYPE_MAP.getOrDefault(ext, "application/octet-stream");

        try (InputStream in = file.getInputStream()) {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucket)
                            .object(objectKey)
                            .stream(in, size, -1)
                            .contentType(contentType)
                            .build()
            );
        } catch (Exception e) {
            log.error("MinIO file upload failed for objectKey={}", objectKey, e);
            throw new BusinessException(500, "文件存储服务上传失败，请检查 MinIO 服务状态");
        }

        String publicBase = minioProperties.getPublicEndpoint();
        publicBase = publicBase == null ? "" : publicBase.trim();
        if (publicBase.endsWith("/")) {
            publicBase = publicBase.substring(0, publicBase.length() - 1);
        }
        String accessibleUrl = publicBase + "/" + bucket + "/" + objectKey;

        FileUploadResultVO vo = new FileUploadResultVO();
        vo.setUrl(accessibleUrl);
        vo.setBucket(bucket);
        vo.setObjectKey(objectKey);
        vo.setOriginalFilename(originalFilename);
        vo.setExt(ext);
        vo.setSize(size);
        vo.setContentType(contentType);
        vo.setBizType(normalizedBizType);
        return vo;
    }

    /**
     * 按 objectKey 从 MinIO 读取文件流，供阶段二活动报名附件一键 ZIP 打包流式导出使用
     */
    public InputStream readObjectStream(String objectKey) {
        if (!StringUtils.hasText(objectKey)) {
            throw new BusinessException("objectKey 不能为空");
        }
        String bucket = minioProperties.getBucketName();
        String cleanedKey = objectKey.startsWith("/") ? objectKey.substring(1) : objectKey;
        try {
            return minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(bucket)
                            .object(cleanedKey)
                            .build()
            );
        } catch (Exception e) {
            log.warn("Failed to read MinIO object '{}': {}", cleanedKey, e.getMessage());
            throw new BusinessException(500, "读取对象存储附件失败：" + cleanedKey);
        }
    }

    /**
     * 从公开访问 URL 反推 objectKey（兼容仅传 url 未传 objectKey 的场景）
     */
    public String resolveObjectKey(String objectKey, String url) {
        if (StringUtils.hasText(objectKey)) {
            return objectKey.trim();
        }
        if (!StringUtils.hasText(url)) {
            return null;
        }
        String marker = "/" + minioProperties.getBucketName() + "/";
        int idx = url.indexOf(marker);
        if (idx >= 0) {
            return url.substring(idx + marker.length());
        }
        return null;
    }

    /**
     * 将内存生成的字节数组（如标准 .docx 手册）直接上传至指定 objectKey，返回公开访问 URL
     */
    public String uploadBytes(byte[] data, String objectKey, String contentType) {
        if (data == null || data.length == 0) {
            throw new BusinessException("上传字节内容不能为空");
        }
        String bucket = minioProperties.getBucketName();
        ensureBucketReady(bucket);
        String cleanedKey = objectKey.startsWith("/") ? objectKey.substring(1) : objectKey;
        try (InputStream in = new java.io.ByteArrayInputStream(data)) {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucket)
                            .object(cleanedKey)
                            .stream(in, data.length, -1)
                            .contentType(contentType)
                            .build()
            );
        } catch (Exception e) {
            log.error("MinIO uploadBytes failed for objectKey={}", cleanedKey, e);
            throw new BusinessException(500, "导出产物写入对象存储失败");
        }
        String publicBase = minioProperties.getPublicEndpoint();
        publicBase = publicBase == null ? "" : publicBase.trim();
        if (publicBase.endsWith("/")) {
            publicBase = publicBase.substring(0, publicBase.length() - 1);
        }
        return publicBase + "/" + bucket + "/" + cleanedKey;
    }

    /**
     * 探测对象是否存在于 MinIO 存储桶（用于 content_hash 导出缓存校验）
     */
    public boolean objectExists(String objectKey) {
        if (!StringUtils.hasText(objectKey)) {
            return false;
        }
        String bucket = minioProperties.getBucketName();
        String cleanedKey = objectKey.startsWith("/") ? objectKey.substring(1) : objectKey;
        try {
            minioClient.statObject(StatObjectArgs.builder().bucket(bucket).object(cleanedKey).build());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private String extractExtension(String filename) {
        if (!StringUtils.hasText(filename)) {
            return "";
        }
        int dotIdx = filename.lastIndexOf('.');
        if (dotIdx < 0 || dotIdx == filename.length() - 1) {
            return "";
        }
        return filename.substring(dotIdx + 1).trim().toLowerCase(Locale.ROOT);
    }

    public void ensureDefaultBucket() {
        ensureBucketReady(minioProperties.getBucketName());
    }

    private void ensureBucketReady(String bucket) {
        if (bucketVerified) {
            return;
        }
        synchronized (this) {
            if (bucketVerified) {
                return;
            }
            try {
                boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
                if (!exists) {
                    minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
                    String publicReadPolicy = """
                            {
                              "Version": "2012-10-17",
                              "Statement": [
                                {
                                  "Effect": "Allow",
                                  "Principal": {"AWS": ["*"]},
                                  "Action": ["s3:GetObject"],
                                  "Resource": ["arn:aws:s3:::%s/*"]
                                }
                              ]
                            }
                            """.formatted(bucket);
                    minioClient.setBucketPolicy(
                            SetBucketPolicyArgs.builder()
                                    .bucket(bucket)
                                    .config(publicReadPolicy)
                                    .build()
                    );
                }
                bucketVerified = true;
            } catch (Exception e) {
                log.warn("Could not auto-verify MinIO bucket '{}': {}", bucket, e.getMessage());
                throw new BusinessException(500, "MinIO 存储桶尚未就绪: " + e.getMessage());
            }
        }
    }
}
