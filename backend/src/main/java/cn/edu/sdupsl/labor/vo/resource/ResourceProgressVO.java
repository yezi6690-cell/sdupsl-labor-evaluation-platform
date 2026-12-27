package cn.edu.sdupsl.labor.vo.resource;

import java.time.LocalDateTime;
import java.util.List;

public class ResourceProgressVO {

    private Long resourceId;
    private String resourceTitle;
    private int totalTargetStudents;
    private int learnedCount;
    private int unlearnedCount;
    private double completionRate;
    private List<ClassProgressItem> classStats;
    private List<StudentProgressItem> learnedStudents;
    private List<StudentProgressItem> unlearnedStudents;

    public static class ClassProgressItem {
        private Long classId;
        private String className;
        private int totalStudents;
        private int learnedStudents;
        private double completionRate;

        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public String getClassName() { return className; }
        public void setClassName(String className) { this.className = className; }
        public int getTotalStudents() { return totalStudents; }
        public void setTotalStudents(int totalStudents) { this.totalStudents = totalStudents; }
        public int getLearnedStudents() { return learnedStudents; }
        public void setLearnedStudents(int learnedStudents) { this.learnedStudents = learnedStudents; }
        public double getCompletionRate() { return completionRate; }
        public void setCompletionRate(double completionRate) { this.completionRate = completionRate; }
    }

    public static class StudentProgressItem {
        private Long studentId;
        private String username;
        private String realName;
        private Long classId;
        private String className;
        private int viewTimes;
        private LocalDateTime firstLearnedAt;
        private LocalDateTime lastLearnedAt;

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
        public int getViewTimes() { return viewTimes; }
        public void setViewTimes(int viewTimes) { this.viewTimes = viewTimes; }
        public LocalDateTime getFirstLearnedAt() { return firstLearnedAt; }
        public void setFirstLearnedAt(LocalDateTime firstLearnedAt) { this.firstLearnedAt = firstLearnedAt; }
        public LocalDateTime getLastLearnedAt() { return lastLearnedAt; }
        public void setLastLearnedAt(LocalDateTime lastLearnedAt) { this.lastLearnedAt = lastLearnedAt; }
    }

    public Long getResourceId() { return resourceId; }
    public void setResourceId(Long resourceId) { this.resourceId = resourceId; }
    public String getResourceTitle() { return resourceTitle; }
    public void setResourceTitle(String resourceTitle) { this.resourceTitle = resourceTitle; }
    public int getTotalTargetStudents() { return totalTargetStudents; }
    public void setTotalTargetStudents(int totalTargetStudents) { this.totalTargetStudents = totalTargetStudents; }
    public int getLearnedCount() { return learnedCount; }
    public void setLearnedCount(int learnedCount) { this.learnedCount = learnedCount; }
    public int getUnlearnedCount() { return unlearnedCount; }
    public void setUnlearnedCount(int unlearnedCount) { this.unlearnedCount = unlearnedCount; }
    public double getCompletionRate() { return completionRate; }
    public void setCompletionRate(double completionRate) { this.completionRate = completionRate; }
    public List<ClassProgressItem> getClassStats() { return classStats; }
    public void setClassStats(List<ClassProgressItem> classStats) { this.classStats = classStats; }
    public List<StudentProgressItem> getLearnedStudents() { return learnedStudents; }
    public void setLearnedStudents(List<StudentProgressItem> learnedStudents) { this.learnedStudents = learnedStudents; }
    public List<StudentProgressItem> getUnlearnedStudents() { return unlearnedStudents; }
    public void setUnlearnedStudents(List<StudentProgressItem> unlearnedStudents) { this.unlearnedStudents = unlearnedStudents; }
}
