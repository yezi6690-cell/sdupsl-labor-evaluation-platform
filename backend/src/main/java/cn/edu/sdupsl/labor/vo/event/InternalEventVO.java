package cn.edu.sdupsl.labor.vo.event;

import cn.edu.sdupsl.labor.dto.event.ExtFormFieldDTO;
import cn.edu.sdupsl.labor.dto.event.SignupAttachmentDTO;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class InternalEventVO {

    private Long id;
    private Long publisherId;
    private String semesterCode;
    private String title;
    private String coverImageUrl;
    private String laborType;
    private String laborTypeLabel;
    private String description;
    private String location;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime eventStartTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime eventEndTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime signupDeadline;

    private Integer maxQuota;
    private Integer currentCount;
    private Integer remainingQuota;
    private Boolean deadlinePassed;
    private List<Long> scopeClassIds;
    private List<String> scopeClassNames;
    private List<ExtFormFieldDTO> extFormSchema;
    private Integer status;
    private LocalDateTime createdAt;

    // 学生视角扩展字段：本人的报名状态与已有填写数据
    private Long mySignupId;
    private Integer mySignupStatus;
    private String myRejectReason;
    private String myContactPhone;
    private Map<String, String> myExtFormData;
    private List<SignupAttachmentDTO> myAttachments;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getPublisherId() { return publisherId; }
    public void setPublisherId(Long publisherId) { this.publisherId = publisherId; }
    public String getSemesterCode() { return semesterCode; }
    public void setSemesterCode(String semesterCode) { this.semesterCode = semesterCode; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCoverImageUrl() { return coverImageUrl; }
    public void setCoverImageUrl(String coverImageUrl) { this.coverImageUrl = coverImageUrl; }
    public String getLaborType() { return laborType; }
    public void setLaborType(String laborType) { this.laborType = laborType; }
    public String getLaborTypeLabel() { return laborTypeLabel; }
    public void setLaborTypeLabel(String laborTypeLabel) { this.laborTypeLabel = laborTypeLabel; }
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
    public Integer getCurrentCount() { return currentCount; }
    public void setCurrentCount(Integer currentCount) { this.currentCount = currentCount; }
    public Integer getRemainingQuota() { return remainingQuota; }
    public void setRemainingQuota(Integer remainingQuota) { this.remainingQuota = remainingQuota; }
    public Boolean getDeadlinePassed() { return deadlinePassed; }
    public void setDeadlinePassed(Boolean deadlinePassed) { this.deadlinePassed = deadlinePassed; }
    public List<Long> getScopeClassIds() { return scopeClassIds; }
    public void setScopeClassIds(List<Long> scopeClassIds) { this.scopeClassIds = scopeClassIds; }
    public List<String> getScopeClassNames() { return scopeClassNames; }
    public void setScopeClassNames(List<String> scopeClassNames) { this.scopeClassNames = scopeClassNames; }
    public List<ExtFormFieldDTO> getExtFormSchema() { return extFormSchema; }
    public void setExtFormSchema(List<ExtFormFieldDTO> extFormSchema) { this.extFormSchema = extFormSchema; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public Long getMySignupId() { return mySignupId; }
    public void setMySignupId(Long mySignupId) { this.mySignupId = mySignupId; }
    public Integer getMySignupStatus() { return mySignupStatus; }
    public void setMySignupStatus(Integer mySignupStatus) { this.mySignupStatus = mySignupStatus; }
    public String getMyRejectReason() { return myRejectReason; }
    public void setMyRejectReason(String myRejectReason) { this.myRejectReason = myRejectReason; }
    public String getMyContactPhone() { return myContactPhone; }
    public void setMyContactPhone(String myContactPhone) { this.myContactPhone = myContactPhone; }
    public Map<String, String> getMyExtFormData() { return myExtFormData; }
    public void setMyExtFormData(Map<String, String> myExtFormData) { this.myExtFormData = myExtFormData; }
    public List<SignupAttachmentDTO> getMyAttachments() { return myAttachments; }
    public void setMyAttachments(List<SignupAttachmentDTO> myAttachments) { this.myAttachments = myAttachments; }
}
