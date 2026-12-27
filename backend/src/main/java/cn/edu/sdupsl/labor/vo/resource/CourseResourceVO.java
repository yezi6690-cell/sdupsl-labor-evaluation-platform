package cn.edu.sdupsl.labor.vo.resource;

import java.time.LocalDateTime;
import java.util.List;

public class CourseResourceVO {

    private Long id;
    private Long teacherId;
    private String teacherName;
    private String semesterCode;
    private String resType;
    private String title;
    private String description;
    private String url;
    private String fileExt;
    private Long fileSize;
    private List<Long> targetClassIds;
    private List<String> targetClassNames;
    private Integer isRequired;
    private Integer viewCount;
    private Integer status;

    // 学生视角学习状态
    private Boolean learned;
    private Integer myViewTimes;
    private LocalDateTime lastLearnedAt;

    // 教师视角完成度概览
    private Integer learnedStudentCount;
    private Integer totalTargetStudents;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }
    public String getTeacherName() { return teacherName; }
    public void setTeacherName(String teacherName) { this.teacherName = teacherName; }
    public String getSemesterCode() { return semesterCode; }
    public void setSemesterCode(String semesterCode) { this.semesterCode = semesterCode; }
    public String getResType() { return resType; }
    public void setResType(String resType) { this.resType = resType; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public String getFileExt() { return fileExt; }
    public void setFileExt(String fileExt) { this.fileExt = fileExt; }
    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
    public List<Long> getTargetClassIds() { return targetClassIds; }
    public void setTargetClassIds(List<Long> targetClassIds) { this.targetClassIds = targetClassIds; }
    public List<String> getTargetClassNames() { return targetClassNames; }
    public void setTargetClassNames(List<String> targetClassNames) { this.targetClassNames = targetClassNames; }
    public Integer getIsRequired() { return isRequired; }
    public void setIsRequired(Integer isRequired) { this.isRequired = isRequired; }
    public Integer getViewCount() { return viewCount; }
    public void setViewCount(Integer viewCount) { this.viewCount = viewCount; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public Boolean getLearned() { return learned; }
    public void setLearned(Boolean learned) { this.learned = learned; }
    public Integer getMyViewTimes() { return myViewTimes; }
    public void setMyViewTimes(Integer myViewTimes) { this.myViewTimes = myViewTimes; }
    public LocalDateTime getLastLearnedAt() { return lastLearnedAt; }
    public void setLastLearnedAt(LocalDateTime lastLearnedAt) { this.lastLearnedAt = lastLearnedAt; }
    public Integer getLearnedStudentCount() { return learnedStudentCount; }
    public void setLearnedStudentCount(Integer learnedStudentCount) { this.learnedStudentCount = learnedStudentCount; }
    public Integer getTotalTargetStudents() { return totalTargetStudents; }
    public void setTotalTargetStudents(Integer totalTargetStudents) { this.totalTargetStudents = totalTargetStudents; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
