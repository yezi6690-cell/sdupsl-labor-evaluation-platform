package cn.edu.sdupsl.labor.vo.crawler;

import java.util.ArrayList;
import java.util.List;

public class CrawlTriggerReportVO {

    private int sourcesExecuted;
    private int totalFoundItems;
    private int matchedKeywords;
    private int newlyInserted;
    private int skippedDuplicates;
    private List<SourceRunResult> details = new ArrayList<>();

    public static class SourceRunResult {
        private Long sourceId;
        private String sourceName;
        private boolean success;
        private int parsedNodes;
        private int insertedCount;
        private int duplicateCount;
        private int consecutiveEmptyCount;
        private String message;

        public Long getSourceId() { return sourceId; }
        public void setSourceId(Long sourceId) { this.sourceId = sourceId; }
        public String getSourceName() { return sourceName; }
        public void setSourceName(String sourceName) { this.sourceName = sourceName; }
        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }
        public int getParsedNodes() { return parsedNodes; }
        public void setParsedNodes(int parsedNodes) { this.parsedNodes = parsedNodes; }
        public int getInsertedCount() { return insertedCount; }
        public void setInsertedCount(int insertedCount) { this.insertedCount = insertedCount; }
        public int getDuplicateCount() { return duplicateCount; }
        public void setDuplicateCount(int duplicateCount) { this.duplicateCount = duplicateCount; }
        public int getConsecutiveEmptyCount() { return consecutiveEmptyCount; }
        public void setConsecutiveEmptyCount(int consecutiveEmptyCount) { this.consecutiveEmptyCount = consecutiveEmptyCount; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }

    public int getSourcesExecuted() { return sourcesExecuted; }
    public void setSourcesExecuted(int sourcesExecuted) { this.sourcesExecuted = sourcesExecuted; }
    public int getTotalFoundItems() { return totalFoundItems; }
    public void setTotalFoundItems(int totalFoundItems) { this.totalFoundItems = totalFoundItems; }
    public int getMatchedKeywords() { return matchedKeywords; }
    public void setMatchedKeywords(int matchedKeywords) { this.matchedKeywords = matchedKeywords; }
    public int getNewlyInserted() { return newlyInserted; }
    public void setNewlyInserted(int newlyInserted) { this.newlyInserted = newlyInserted; }
    public int getSkippedDuplicates() { return skippedDuplicates; }
    public void setSkippedDuplicates(int skippedDuplicates) { this.skippedDuplicates = skippedDuplicates; }
    public List<SourceRunResult> getDetails() { return details; }
    public void setDetails(List<SourceRunResult> details) { this.details = details; }
}
