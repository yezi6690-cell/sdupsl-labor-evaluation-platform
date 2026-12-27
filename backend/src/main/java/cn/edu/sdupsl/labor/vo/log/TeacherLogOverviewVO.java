package cn.edu.sdupsl.labor.vo.log;

import cn.edu.sdupsl.labor.common.api.PageResponse;

import java.util.List;

public class TeacherLogOverviewVO {

    private String semesterCode;
    private List<ClassLogStat> classStats;
    private PageResponse<PracticeLogVO> logs;

    public static class ClassLogStat {
        private Long classId;
        private String className;
        private long totalStudents;
        private long participatedStudents;
        private double participationRate;
        private long totalLogs;

        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public String getClassName() { return className; }
        public void setClassName(String className) { this.className = className; }
        public long getTotalStudents() { return totalStudents; }
        public void setTotalStudents(long totalStudents) { this.totalStudents = totalStudents; }
        public long getParticipatedStudents() { return participatedStudents; }
        public void setParticipatedStudents(long participatedStudents) { this.participatedStudents = participatedStudents; }
        public double getParticipationRate() { return participationRate; }
        public void setParticipationRate(double participationRate) { this.participationRate = participationRate; }
        public long getTotalLogs() { return totalLogs; }
        public void setTotalLogs(long totalLogs) { this.totalLogs = totalLogs; }
    }

    public String getSemesterCode() { return semesterCode; }
    public void setSemesterCode(String semesterCode) { this.semesterCode = semesterCode; }
    public List<ClassLogStat> getClassStats() { return classStats; }
    public void setClassStats(List<ClassLogStat> classStats) { this.classStats = classStats; }
    public PageResponse<PracticeLogVO> getLogs() { return logs; }
    public void setLogs(PageResponse<PracticeLogVO> logs) { this.logs = logs; }
}
