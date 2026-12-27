package cn.edu.sdupsl.labor.dto.crawler;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CrawlSourceSaveRequest {

    private Long deptId;

    @NotBlank(message = "数据源名称不能为空")
    @Size(max = 64)
    private String sourceName;

    @NotBlank(message = "站点根域名 baseUrl 不能为空")
    @Size(max = 255)
    private String baseUrl;

    @NotBlank(message = "通知列表页 listUrl 不能为空")
    @Size(max = 512)
    private String listUrl;

    @NotBlank(message = "列表条目 CSS 选择器不能为空")
    @Size(max = 128)
    private String itemSelector;

    @NotBlank(message = "标题超链接 CSS 选择器不能为空")
    @Size(max = 128)
    private String titleSelector;

    @Size(max = 128)
    private String dateSelector;

    @Size(max = 128)
    private String contentSelector;

    @Size(max = 512)
    private String keywordWhitelist;

    private Integer defaultAuditStatus = 1;
    private Integer isEnabled = 1;

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }
    public String getSourceName() { return sourceName; }
    public void setSourceName(String sourceName) { this.sourceName = sourceName; }
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getListUrl() { return listUrl; }
    public void setListUrl(String listUrl) { this.listUrl = listUrl; }
    public String getItemSelector() { return itemSelector; }
    public void setItemSelector(String itemSelector) { this.itemSelector = itemSelector; }
    public String getTitleSelector() { return titleSelector; }
    public void setTitleSelector(String titleSelector) { this.titleSelector = titleSelector; }
    public String getDateSelector() { return dateSelector; }
    public void setDateSelector(String dateSelector) { this.dateSelector = dateSelector; }
    public String getContentSelector() { return contentSelector; }
    public void setContentSelector(String contentSelector) { this.contentSelector = contentSelector; }
    public String getKeywordWhitelist() { return keywordWhitelist; }
    public void setKeywordWhitelist(String keywordWhitelist) { this.keywordWhitelist = keywordWhitelist; }
    public Integer getDefaultAuditStatus() { return defaultAuditStatus; }
    public void setDefaultAuditStatus(Integer defaultAuditStatus) { this.defaultAuditStatus = defaultAuditStatus; }
    public Integer getIsEnabled() { return isEnabled; }
    public void setIsEnabled(Integer isEnabled) { this.isEnabled = isEnabled; }
}
