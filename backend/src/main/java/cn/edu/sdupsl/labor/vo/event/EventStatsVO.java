package cn.edu.sdupsl.labor.vo.event;

import cn.edu.sdupsl.labor.common.api.PageResponse;
import cn.edu.sdupsl.labor.dto.event.SignupAttachmentDTO;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class EventStatsVO {

    private InternalEventVO event;
    private long validSignupCount;
    private int maxQuota;
    private Integer remainingQuota;
    private List<NameCountItem> deptDistribution;
    private List<NameCountItem> classDistribution;
    private PageResponse<SignupDetailVO> signups;

    public static class NameCountItem {
        private String name;
        private long count;

        public NameCountItem() {}
        public NameCountItem(String name, long count) {
            this.name = name;
            this.count = count;
        }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public long getCount() { return count; }
        public void setCount(long count) { this.count = count; }
    }

    public static class SignupDetailVO {
        private Long id;
        private Long eventId;
        private Long studentId;
        private String username;
        private String realName;
        private Long deptId;
        private String deptName;
        private Long classId;
        private String className;
        private String majorName;
        private String contactPhone;
        private Map<String, String> extFormData;
        private List<SignupAttachmentDTO> attachments;
        private Integer signupStatus;
        private String rejectReason;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getEventId() { return eventId; }
        public void setEventId(Long eventId) { this.eventId = eventId; }
        public Long getStudentId() { return studentId; }
        public void setStudentId(Long studentId) { this.studentId = studentId; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getRealName() { return realName; }
        public void setRealName(String realName) { this.realName = realName; }
        public Long getDeptId() { return deptId; }
        public void setDeptId(Long deptId) { this.deptId = deptId; }
        public String getDeptName() { return deptName; }
        public void setDeptName(String deptName) { this.deptName = deptName; }
        public Long getClassId() { return classId; }
        public void setClassId(Long classId) { this.classId = classId; }
        public String getClassName() { return className; }
        public void setClassName(String className) { this.className = className; }
        public String getMajorName() { return majorName; }
        public void setMajorName(String majorName) { this.majorName = majorName; }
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
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public InternalEventVO getEvent() { return event; }
    public void setEvent(InternalEventVO event) { this.event = event; }
    public long getValidSignupCount() { return validSignupCount; }
    public void setValidSignupCount(long validSignupCount) { this.validSignupCount = validSignupCount; }
    public int getMaxQuota() { return maxQuota; }
    public void setMaxQuota(int maxQuota) { this.maxQuota = maxQuota; }
    public Integer getRemainingQuota() { return remainingQuota; }
    public void setRemainingQuota(Integer remainingQuota) { this.remainingQuota = remainingQuota; }
    public List<NameCountItem> getDeptDistribution() { return deptDistribution; }
    public void setDeptDistribution(List<NameCountItem> deptDistribution) { this.deptDistribution = deptDistribution; }
    public List<NameCountItem> getClassDistribution() { return classDistribution; }
    public void setClassDistribution(List<NameCountItem> classDistribution) { this.classDistribution = classDistribution; }
    public PageResponse<SignupDetailVO> getSignups() { return signups; }
    public void setSignups(PageResponse<SignupDetailVO> signups) { this.signups = signups; }
}
