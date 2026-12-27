package cn.edu.sdupsl.labor.vo.event;

import cn.edu.sdupsl.labor.dto.event.SignupAttachmentDTO;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class StudentSignupRecordVO {

    private Long signupId;
    private Long eventId;
    private String eventTitle;
    private String semesterCode;
    private String laborType;
    private String laborTypeLabel;
    private String location;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime eventStartTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime eventEndTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime signupDeadline;

    private Boolean deadlinePassed;
    private String contactPhone;
    private Map<String, String> extFormData;
    private List<SignupAttachmentDTO> attachments;
    private Integer signupStatus;
    private String rejectReason;
    private LocalDateTime signupTime;

    public Long getSignupId() { return signupId; }
    public void setSignupId(Long signupId) { this.signupId = signupId; }
    public Long getEventId() { return eventId; }
    public void setEventId(Long eventId) { this.eventId = eventId; }
    public String getEventTitle() { return eventTitle; }
    public void setEventTitle(String eventTitle) { this.eventTitle = eventTitle; }
    public String getSemesterCode() { return semesterCode; }
    public void setSemesterCode(String semesterCode) { this.semesterCode = semesterCode; }
    public String getLaborType() { return laborType; }
    public void setLaborType(String laborType) { this.laborType = laborType; }
    public String getLaborTypeLabel() { return laborTypeLabel; }
    public void setLaborTypeLabel(String laborTypeLabel) { this.laborTypeLabel = laborTypeLabel; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public LocalDateTime getEventStartTime() { return eventStartTime; }
    public void setEventStartTime(LocalDateTime eventStartTime) { this.eventStartTime = eventStartTime; }
    public LocalDateTime getEventEndTime() { return eventEndTime; }
    public void setEventEndTime(LocalDateTime eventEndTime) { this.eventEndTime = eventEndTime; }
    public LocalDateTime getSignupDeadline() { return signupDeadline; }
    public void setSignupDeadline(LocalDateTime signupDeadline) { this.signupDeadline = signupDeadline; }
    public Boolean getDeadlinePassed() { return deadlinePassed; }
    public void setDeadlinePassed(Boolean deadlinePassed) { this.deadlinePassed = deadlinePassed; }
    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }
    public Map<String, String> getExtFormData() { return extFormData; }
    public void setExtFormData(Map<String, String> extFormData) { this.extFormData = extFormData; }
    public List<SignupAttachmentDTO> getAttachments() { return attachments; }
    public void setAttachments(List<SignupAttachmentDTO> attachments) { this.attachments = attachments; }
    public Integer getSignupStatus() { return signupStatus; }
    public void setSignupStatus(Integer signupStatus) { this.signupStatus = signupStatus; }
    public String getRejectReason() { return rejectReason; }
    public void setRejectReason(String rejectReason) { this.rejectReason = rejectReason; }
    public LocalDateTime getSignupTime() { return signupTime; }
    public void setSignupTime(LocalDateTime signupTime) { this.signupTime = signupTime; }
}
