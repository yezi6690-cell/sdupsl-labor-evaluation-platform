package cn.edu.sdupsl.labor.vo.handbook;

import cn.edu.sdupsl.labor.common.api.PageResponse;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

public class TeacherHandbookListVO {

    private String semesterCode;
    private Map<String, Long> statusSummary;
    private PageResponse<StudentHandbookRow> students;

    public static class StudentHandbookRow {
        private Long studentId;
        private String username;
        private String realName;
        private Long classId;
        private String className;
        private Long handbookId;
        /**
         * -1 表示未开始，0-草稿, 1-待批阅, 2-退回修改, 3-已评分, 4-毕业封存
         */
        private Integer submitStatus;
        private String submitStatusLabel;
        private int theoryWordCount;
        private int dailyWordCount;
        private int serviceWordCount;
        private int proWordCount;
        private int valueAddedCount;
        private BigDecimal scoreTotal;
        private LocalDateTime submittedAt;
        private LocalDateTime updatedAt;

        public Long getStudentId() { return studentId; }
        public void setStudentId(Long studentId) { this.studentId = studentId; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getRealName() { return realName; }
        public void setRealName(String realName) { this.realName = realName; }
        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public String getClassName() { return className; }
        public void setClassName(String className) { this.className = className; }
        public Long getHandbookId() { return handbookId; }
        public void setHandbookId(Long handbookId) { this.handbookId = handbookId; }
        public Integer getSubmitStatus() { return submitStatus; }
        public void setSubmitStatus(Integer submitStatus) { this.submitStatus = submitStatus; }
        public String getSubmitStatusLabel() { return submitStatusLabel; }
        public void setSubmitStatusLabel(String submitStatusLabel) { this.submitStatusLabel = submitStatusLabel; }
        public int getTheoryWordCount() { return theoryWordCount; }
        public void setTheoryWordCount(int theoryWordCount) { this.theoryWordCount = theoryWordCount; }
        public int getDailyWordCount() { return dailyWordCount; }
        public void setDailyWordCount(int dailyWordCount) { this.dailyWordCount = dailyWordCount; }
        public int getServiceWordCount() { return serviceWordCount; }
        public void setServiceWordCount(int serviceWordCount) { this.serviceWordCount = serviceWordCount; }
        public int getProWordCount() { return proWordCount; }
        public void setProWordCount(int proWordCount) { this.proWordCount = proWordCount; }
        public int getValueAddedCount() { return valueAddedCount; }
        public void setValueAddedCount(int valueAddedCount) { this.valueAddedCount = valueAddedCount; }
        public BigDecimal getScoreTotal() { return scoreTotal; }
        public void setScoreTotal(BigDecimal scoreTotal) { this.scoreTotal = scoreTotal; }
        public LocalDateTime getSubmittedAt() { return submittedAt; }
        public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
        public LocalDateTime getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    }

    public String getSemesterCode() { return semesterCode; }
    public void setSemesterCode(String semesterCode) { this.semesterCode = semesterCode; }
    public Map<String, Long> getStatusSummary() { return statusSummary; }
    public void setStatusSummary(Map<String, Long> statusSummary) { this.statusSummary = statusSummary; }
    public PageResponse<StudentHandbookRow> getStudents() { return students; }
    public void setStudents(PageResponse<StudentHandbookRow> students) { this.students = students; }
}
