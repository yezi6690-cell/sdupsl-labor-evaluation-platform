package cn.edu.sdupsl.labor.dto.event;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public class InternalEventSaveRequest {

    private String semesterCode;

    @NotBlank(message = "活动标题不能为空")
    @Size(max = 200)
    private String title;

    @Size(max = 512)
    private String coverImageUrl;

    @NotBlank(message = "劳动分类不能为空")
    private String laborType;

    @NotBlank(message = "活动详情说明不能为空")
    private String description;

    @NotBlank(message = "活动地点不能为空")
    @Size(max = 128)
    private String location;

    @NotNull(message = "活动开始时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime eventStartTime;

    @NotNull(message = "活动结束时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime eventEndTime;

    @NotNull(message = "报名截止时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime signupDeadline;

    @Min(value = 0, message = "人数上限不能小于0（0表示不限）")
    private Integer maxQuota = 0;

    private List<Long> scopeClassIds;

    private List<ExtFormFieldDTO> extFormSchema;

    private Integer status = 1;

    public String getSemesterCode() { return semesterCode; }
    public void setSemesterCode(String semesterCode) { this.semesterCode = semesterCode; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCoverImageUrl() { return coverImageUrl; }
    public void setCoverImageUrl(String coverImageUrl) { this.coverImageUrl = coverImageUrl; }
    public String getLaborType() { return laborType; }
    public void setLaborType(String laborType) { this.laborType = laborType; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public LocalDateTime getEventStartTime() { return eventStartTime; }
    public void setEventStartTime(LocalDateTime eventStartTime) { this.eventStartTime = eventStartTime; }
    public LocalDateTime getEventEndTime() { return eventEndTime; }
    public void setEventEndTime(LocalDateTime eventEndTime) { this.eventEndTime = eventEndTime; }
    public LocalDateTime getSignupDeadline() { return signupDeadline; }
    public void setSignupDeadline(LocalDateTime signupDeadline) { this.signupDeadline = signupDeadline; }
    public Integer getMaxQuota() { return maxQuota; }
    public void setMaxQuota(Integer maxQuota) { this.maxQuota = maxQuota; }
    public List<Long> getScopeClassIds() { return scopeClassIds; }
    public void setScopeClassIds(List<Long> scopeClassIds) { this.scopeClassIds = scopeClassIds; }
    public List<ExtFormFieldDTO> getExtFormSchema() { return extFormSchema; }
    public void setExtFormSchema(List<ExtFormFieldDTO> extFormSchema) { this.extFormSchema = extFormSchema; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
