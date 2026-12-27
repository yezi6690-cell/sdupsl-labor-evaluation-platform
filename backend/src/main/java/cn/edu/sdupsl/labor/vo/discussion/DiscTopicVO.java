package cn.edu.sdupsl.labor.vo.discussion;

import java.time.LocalDateTime;
import java.util.List;

public class DiscTopicVO {

    private Long id;
    private Long teacherId;
    private String teacherName;
    private String semesterCode;
    private Long linkedEventId;
    private String linkedEventTitle;
    private String laborType;
    private String laborTypeLabel;
    private String title;
    private String promptContent;
    private List<Long> targetClassIds;
    private List<String> targetClassNames;
    private LocalDateTime deadline;
    private boolean deadlinePassed;
    private int postCount;
    private Integer status;
    private boolean canManage;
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
    public Long getLinkedEventId() { return linkedEventId; }
    public void setLinkedEventId(Long linkedEventId) { this.linkedEventId = linkedEventId; }
    public String getLinkedEventTitle() { return linkedEventTitle; }
    public void setLinkedEventTitle(String linkedEventTitle) { this.linkedEventTitle = linkedEventTitle; }
    public String getLaborType() { return laborType; }
    public void setLaborType(String laborType) { this.laborType = laborType; }
    public String getLaborTypeLabel() { return laborTypeLabel; }
    public void setLaborTypeLabel(String laborTypeLabel) { this.laborTypeLabel = laborTypeLabel; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getPromptContent() { return promptContent; }
    public void setPromptContent(String promptContent) { this.promptContent = promptContent; }
    public List<Long> getTargetClassIds() { return targetClassIds; }
    public void setTargetClassIds(List<Long> targetClassIds) { this.targetClassIds = targetClassIds; }
    public List<String> getTargetClassNames() { return targetClassNames; }
    public void setTargetClassNames(List<String> targetClassNames) { this.targetClassNames = targetClassNames; }
    public LocalDateTime getDeadline() { return deadline; }
    public void setDeadline(LocalDateTime deadline) { this.deadline = deadline; }
    public boolean isDeadlinePassed() { return deadlinePassed; }
    public void setDeadlinePassed(boolean deadlinePassed) { this.deadlinePassed = deadlinePassed; }
    public int getPostCount() { return postCount; }
    public void setPostCount(int postCount) { this.postCount = postCount; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public boolean isCanManage() { return canManage; }
    public void setCanManage(boolean canManage) { this.canManage = canManage; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
