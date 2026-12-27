package cn.edu.sdupsl.labor.dto.discussion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.time.LocalDateTime;
import java.util.List;

public class TopicSaveRequest {

    private String semesterCode;
    private Long linkedEventId;
    private String laborType;

    @NotBlank(message = "讨论话题标题不能为空")
    private String title;

    @NotBlank(message = "征集要求与引导语不能为空")
    private String promptContent;

    @NotEmpty(message = "请至少选择一个参与讨论的班级")
    private List<Long> targetClassIds;

    private LocalDateTime deadline;
    private Integer status;

    public String getSemesterCode() { return semesterCode; }
    public void setSemesterCode(String semesterCode) { this.semesterCode = semesterCode; }
    public Long getLinkedEventId() { return linkedEventId; }
    public void setLinkedEventId(Long linkedEventId) { this.linkedEventId = linkedEventId; }
    public String getLaborType() { return laborType; }
    public void setLaborType(String laborType) { this.laborType = laborType; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getPromptContent() { return promptContent; }
    public void setPromptContent(String promptContent) { this.promptContent = promptContent; }
    public List<Long> getTargetClassIds() { return targetClassIds; }
    public void setTargetClassIds(List<Long> targetClassIds) { this.targetClassIds = targetClassIds; }
    public LocalDateTime getDeadline() { return deadline; }
    public void setDeadline(LocalDateTime deadline) { this.deadline = deadline; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
