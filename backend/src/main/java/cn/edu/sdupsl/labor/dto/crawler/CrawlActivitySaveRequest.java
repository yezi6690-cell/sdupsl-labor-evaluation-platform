package cn.edu.sdupsl.labor.dto.crawler;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class CrawlActivitySaveRequest {

    @NotBlank(message = "活动通知标题不能为空")
    @Size(max = 255)
    private String title;

    @NotBlank(message = "发布部门或学院名称不能为空")
    @Size(max = 64)
    private String sourceDept;

    @NotBlank(message = "原网页超链接不能为空")
    @Size(max = 512)
    private String originUrl;

    @Size(max = 512)
    private String applyUrl;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate publishDate;

    @Size(max = 500)
    private String summary;

    private Integer isPinned = 0;
    private Integer auditStatus = 1;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSourceDept() { return sourceDept; }
    public void setSourceDept(String sourceDept) { this.sourceDept = sourceDept; }
    public String getOriginUrl() { return originUrl; }
    public void setOriginUrl(String originUrl) { this.originUrl = originUrl; }
    public String getApplyUrl() { return applyUrl; }
    public void setApplyUrl(String applyUrl) { this.applyUrl = applyUrl; }
    public LocalDate getPublishDate() { return publishDate; }
    public void setPublishDate(LocalDate publishDate) { this.publishDate = publishDate; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public Integer getIsPinned() { return isPinned; }
    public void setIsPinned(Integer isPinned) { this.isPinned = isPinned; }
    public Integer getAuditStatus() { return auditStatus; }
    public void setAuditStatus(Integer auditStatus) { this.auditStatus = auditStatus; }
}
