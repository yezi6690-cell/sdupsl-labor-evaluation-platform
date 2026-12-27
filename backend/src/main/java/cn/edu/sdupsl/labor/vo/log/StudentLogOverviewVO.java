package cn.edu.sdupsl.labor.vo.log;

import java.util.List;
import java.util.Map;

public class StudentLogOverviewVO {

    private String semesterCode;
    private Map<String, TypeSummary> summaryByType;
    private List<PracticeLogVO> logs;

    public static class TypeSummary {
        private String laborType;
        private String laborTypeLabel;
        private int logCount;
        private int maxWordCount;
        private int totalImageCount;

        public TypeSummary() {}
        public TypeSummary(String laborType, String laborTypeLabel) {
            this.laborType = laborType;
            this.laborTypeLabel = laborTypeLabel;
        }
        public String getLaborType() { return laborType; }
        public void setLaborType(String laborType) { this.laborType = laborType; }
        public String getLaborTypeLabel() { return laborTypeLabel; }
        public void setLaborTypeLabel(String laborTypeLabel) { this.laborTypeLabel = laborTypeLabel; }
        public int getLogCount() { return logCount; }
        public void setLogCount(int logCount) { this.logCount = logCount; }
        public int getMaxWordCount() { return maxWordCount; }
        public void setMaxWordCount(int maxWordCount) { this.maxWordCount = maxWordCount; }
        public int getTotalImageCount() { return totalImageCount; }
        public void setTotalImageCount(int totalImageCount) { this.totalImageCount = totalImageCount; }
    }

    public String getSemesterCode() { return semesterCode; }
    public void setSemesterCode(String semesterCode) { this.semesterCode = semesterCode; }
    public Map<String, TypeSummary> getSummaryByType() { return summaryByType; }
    public void setSummaryByType(Map<String, TypeSummary> summaryByType) { this.summaryByType = summaryByType; }
    public List<PracticeLogVO> getLogs() { return logs; }
    public void setLogs(List<PracticeLogVO> logs) { this.logs = logs; }
}
