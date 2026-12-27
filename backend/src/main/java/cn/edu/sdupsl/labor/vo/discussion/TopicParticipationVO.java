package cn.edu.sdupsl.labor.vo.discussion;

import java.util.List;

public class TopicParticipationVO {

    private Long topicId;
    private String topicTitle;
    private int totalStudents;
    private int postedStudents;
    private int unpostedStudents;
    private double participationRate;
    private List<ClassStatItem> classStats;
    private List<StudentItem> unpostedStudentList;

    public static class ClassStatItem {
        private Long classId;
        private String className;
        private int totalStudents;
        private int postedStudents;
        private double participationRate;

        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public String getClassName() { return className; }
        public void setClassName(String className) { this.className = className; }
        public int getTotalStudents() { return totalStudents; }
        public void setTotalStudents(int totalStudents) { this.totalStudents = totalStudents; }
        public int getPostedStudents() { return postedStudents; }
        public void setPostedStudents(int postedStudents) { this.postedStudents = postedStudents; }
        public double getParticipationRate() { return participationRate; }
        public void setParticipationRate(double participationRate) { this.participationRate = participationRate; }
    }

    public static class StudentItem {
        private Long studentId;
        private String username;
        private String realName;
        private Long classId;
        private String className;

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
    }

    public Long getTopicId() { return topicId; }
    public void setTopicId(Long topicId) { this.topicId = topicId; }
    public String getTopicTitle() { return topicTitle; }
    public void setTopicTitle(String topicTitle) { this.topicTitle = topicTitle; }
    public int getTotalStudents() { return totalStudents; }
    public void setTotalStudents(int totalStudents) { this.totalStudents = totalStudents; }
    public int getPostedStudents() { return postedStudents; }
    public void setPostedStudents(int postedStudents) { this.postedStudents = postedStudents; }
    public int getUnpostedStudents() { return unpostedStudents; }
    public void setUnpostedStudents(int unpostedStudents) { this.unpostedStudents = unpostedStudents; }
    public double getParticipationRate() { return participationRate; }
    public void setParticipationRate(double participationRate) { this.participationRate = participationRate; }
    public List<ClassStatItem> getClassStats() { return classStats; }
    public void setClassStats(List<ClassStatItem> classStats) { this.classStats = classStats; }
    public List<StudentItem> getUnpostedStudentList() { return unpostedStudentList; }
    public void setUnpostedStudentList(List<StudentItem> unpostedStudentList) { this.unpostedStudentList = unpostedStudentList; }
}
