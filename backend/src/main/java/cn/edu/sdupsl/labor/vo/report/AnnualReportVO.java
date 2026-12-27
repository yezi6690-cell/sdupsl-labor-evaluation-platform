package cn.edu.sdupsl.labor.vo.report;

import java.time.LocalDateTime;
import java.util.Map;

public class AnnualReportVO {

    private Long id;
    private Long studentId;
    private String username;
    private String realName;
    private String deptName;
    private String className;
    private Integer classLifecycleStatus;
    private String yearLabel;
    private Map<String, Object> metrics;
    private String teacherQuote;
    private String summaryText;
    private String posterImgUrl;
    private LocalDateTime generatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getRealName() { return realName; }
    public void setRealName(String realName) { this.realName = realName; }
    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public Integer getClassLifecycleStatus() { return classLifecycleStatus; }
    public void setClassLifecycleStatus(Integer classLifecycleStatus) { this.classLifecycleStatus = classLifecycleStatus; }
    public String getYearLabel() { return yearLabel; }
    public void setYearLabel(String yearLabel) { this.yearLabel = yearLabel; }
    public Map<String, Object> getMetrics() { return metrics; }
    public void setMetrics(Map<String, Object> metrics) { this.metrics = metrics; }
    public String getTeacherQuote() { return teacherQuote; }
    public void setTeacherQuote(String teacherQuote) { this.teacherQuote = teacherQuote; }
    public String getSummaryText() { return summaryText; }
    public void setSummaryText(String summaryText) { this.summaryText = summaryText; }
    public String getPosterImgUrl() { return posterImgUrl; }
    public void setPosterImgUrl(String posterImgUrl) { this.posterImgUrl = posterImgUrl; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }
}
