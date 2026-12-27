package cn.edu.sdupsl.labor.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.time.LocalDateTime;

@TableName("act_crawl_source")
public class ActCrawlSource implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long deptId;
    private String sourceName;
    private String baseUrl;
    private String listUrl;
    private String itemSelector;
    private String titleSelector;
    private String dateSelector;
    private String contentSelector;
    private String keywordWhitelist;
    private Integer defaultAuditStatus;
    private Integer consecutiveEmptyCount;
    private LocalDateTime lastCrawlAt;
    private String lastCrawlMsg;
    private Integer isEnabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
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
    public Integer getConsecutiveEmptyCount() { return consecutiveEmptyCount; }
    public void setConsecutiveEmptyCount(Integer consecutiveEmptyCount) { this.consecutiveEmptyCount = consecutiveEmptyCount; }
    public LocalDateTime getLastCrawlAt() { return lastCrawlAt; }
    public void setLastCrawlAt(LocalDateTime lastCrawlAt) { this.lastCrawlAt = lastCrawlAt; }
    public String getLastCrawlMsg() { return lastCrawlMsg; }
    public void setLastCrawlMsg(String lastCrawlMsg) { this.lastCrawlMsg = lastCrawlMsg; }
    public Integer getIsEnabled() { return isEnabled; }
    public void setIsEnabled(Integer isEnabled) { this.isEnabled = isEnabled; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
