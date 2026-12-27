package cn.edu.sdupsl.labor.service;

import cn.edu.sdupsl.labor.common.exception.BusinessException;
import cn.edu.sdupsl.labor.entity.EvalHandbook;
import cn.edu.sdupsl.labor.mapper.EvalHandbookMapper;
import cn.edu.sdupsl.labor.vo.handbook.ExportDocxResultVO;
import cn.edu.sdupsl.labor.vo.handbook.HandbookDetailVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * 标准 Word (.docx) 手册导出与 content_hash 秒级缓存 + 并发限流服务：
 * - 同一手册内容未变更且 MinIO 缓存产物有效时，直接命中缓存返回，避免重复消耗 CPU；
 * - 单机限制最多 8 个并发 Word 渲染线程（Semaphore(8)），防止期末集中导出压垮服务；
 * - 不受 @CheckClassActive 限制，确保毕业封存期班级仍可只读导出下载档案。
 */
@Service
public class HandbookExportService {

    private static final Logger log = LoggerFactory.getLogger(HandbookExportService.class);
    public static final String DOCX_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document";

    private final Semaphore renderSemaphore = new Semaphore(8);

    private final HandbookService handbookService;
    private final EvalHandbookMapper handbookMapper;
    private final SdupslHandbookDocxRenderer docxRenderer;
    private final MinioFileService minioFileService;
    private final ObjectMapper objectMapper;

    public record DownloadableDocx(String fileName, byte[] bytes, ExportDocxResultVO meta) {
    }

    public HandbookExportService(
            HandbookService handbookService,
            EvalHandbookMapper handbookMapper,
            SdupslHandbookDocxRenderer docxRenderer,
            MinioFileService minioFileService,
            ObjectMapper objectMapper) {
        this.handbookService = handbookService;
        this.handbookMapper = handbookMapper;
        this.docxRenderer = docxRenderer;
        this.minioFileService = minioFileService;
        this.objectMapper = objectMapper;
    }

    public ExportDocxResultVO exportDocx(Long handbookId) {
        return exportInternal(handbookId, false).meta();
    }

    public DownloadableDocx downloadDocx(Long handbookId) {
        return exportInternal(handbookId, true);
    }

    private DownloadableDocx exportInternal(Long handbookId, boolean requireBytes) {
        // 统一角色与班级数据隔离鉴权（STUDENT 仅限本人，TEACHER 仅限所辖班级，ADMIN 全校）
        HandbookDetailVO detail = handbookService.getAuthorizedHandbookDetail(handbookId);
        EvalHandbook entity = handbookMapper.selectById(handbookId);
        if (entity == null) {
            throw new BusinessException(404, "目标评价手册不存在");
        }

        String contentHash = computeContentHash(detail);
        String objectKey = buildObjectKey(detail.getSemesterCode(), detail.getUsername());
        String downloadFileName = detail.getUsername() + "_" + detail.getRealName() + "_劳动修养评价手册.docx";

        // 1. 检查 content_hash 缓存命中
        if (contentHash.equals(entity.getContentHash())
                && StringUtils.hasText(entity.getExportedDocxUrl())
                && StringUtils.hasText(entity.getDocxSha256())
                && minioFileService.objectExists(objectKey)) {
            byte[] cachedBytes = null;
            if (requireBytes) {
                try (InputStream in = minioFileService.readObjectStream(objectKey)) {
                    cachedBytes = in.readAllBytes();
                } catch (Exception ex) {
                    log.debug("Cache read fallback to re-render for handbookId={}: {}", handbookId, ex.getMessage());
                }
            }
            if (!requireBytes || (cachedBytes != null && cachedBytes.length > 0)) {
                ExportDocxResultVO meta = new ExportDocxResultVO();
                meta.setHandbookId(handbookId);
                meta.setFileName(downloadFileName);
                meta.setDownloadUrl(entity.getExportedDocxUrl());
                meta.setObjectKey(objectKey);
                meta.setContentHash(contentHash);
                meta.setDocxSha256(entity.getDocxSha256());
                meta.setCacheHit(true);
                meta.setFileSize(cachedBytes != null ? cachedBytes.length : 0);
                return new DownloadableDocx(downloadFileName, cachedBytes, meta);
            }
        }

        // 2. 缓存未命中：受并发信号量保护渲染最新 Word 文档
        boolean acquired = false;
        try {
            acquired = renderSemaphore.tryAcquire(15, TimeUnit.SECONDS);
            if (!acquired) {
                throw new BusinessException("当前导出评价手册人数较多，请稍候 3 秒再试");
            }
            byte[] docxBytes = docxRenderer.renderDocx(detail);
            String docxSha256 = sha256Hex(docxBytes);
            String url = minioFileService.uploadBytes(docxBytes, objectKey, DOCX_CONTENT_TYPE);

            entity.setContentHash(contentHash);
            entity.setExportedDocxUrl(url);
            entity.setDocxSha256(docxSha256);
            handbookMapper.updateById(entity);

            ExportDocxResultVO meta = new ExportDocxResultVO();
            meta.setHandbookId(handbookId);
            meta.setFileName(downloadFileName);
            meta.setDownloadUrl(url);
            meta.setObjectKey(objectKey);
            meta.setContentHash(contentHash);
            meta.setDocxSha256(docxSha256);
            meta.setCacheHit(false);
            meta.setFileSize(docxBytes.length);
            return new DownloadableDocx(downloadFileName, docxBytes, meta);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new BusinessException("导出渲染队列等待被中断，请重试");
        } catch (IOException ioe) {
            log.error("Failed to generate Word handbook for id={}", handbookId, ioe);
            throw new BusinessException(500, "生成标准 Word 手册失败：" + ioe.getMessage());
        } finally {
            if (acquired) {
                renderSemaphore.release();
            }
        }
    }

    public String computeContentHash(HandbookDetailVO vo) {
        try {
            Map<String, Object> snapshot = new LinkedHashMap<>();
            snapshot.put("semesterCode", vo.getSemesterCode());
            snapshot.put("academicYear", vo.getAcademicYear());
            snapshot.put("deptName", vo.getDeptName());
            snapshot.put("majorName", vo.getMajorName());
            snapshot.put("className", vo.getClassName());
            snapshot.put("realName", vo.getRealName());
            snapshot.put("username", vo.getUsername());
            snapshot.put("theoryFinished", vo.getTheoryFinished());
            snapshot.put("theoryScreenshotUrl", vo.getTheoryScreenshotUrl());
            snapshot.put("theoryEssay", vo.getTheoryEssay());
            snapshot.put("dailyTitle", vo.getDailyTitle());
            snapshot.put("dailyEssay", vo.getDailyEssay());
            snapshot.put("dailyImages", vo.getDailyImages());
            snapshot.put("serviceTitle", vo.getServiceTitle());
            snapshot.put("serviceEssay", vo.getServiceEssay());
            snapshot.put("serviceImages", vo.getServiceImages());
            snapshot.put("proStoryTitle", vo.getProStoryTitle());
            snapshot.put("proStoryEssay", vo.getProStoryEssay());
            snapshot.put("proImages", vo.getProImages());
            snapshot.put("valueAddedItems", vo.getValueAddedItems());
            snapshot.put("submitStatus", vo.getSubmitStatus());
            snapshot.put("grade", vo.getGrade());
            byte[] jsonBytes = objectMapper.writeValueAsBytes(snapshot);
            return sha256Hex(jsonBytes);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to compute handbook content_hash", e);
        }
    }

    private String buildObjectKey(String semesterCode, String username) {
        String safeSem = semesterCode != null ? semesterCode.replaceAll("[^a-zA-Z0-9_-]", "") : "default";
        String safeUser = username != null ? username.replaceAll("[^a-zA-Z0-9_-]", "") : "student";
        return "handbook_docx/" + safeSem + "/" + safeUser + "_劳动修养评价手册.docx";
    }

    private String sha256Hex(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(bytes);
            StringBuilder sb = new StringBuilder(64);
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }
}
