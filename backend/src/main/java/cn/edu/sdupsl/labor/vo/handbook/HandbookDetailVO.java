package cn.edu.sdupsl.labor.vo.handbook;

import cn.edu.sdupsl.labor.dto.handbook.ProImageAnchorDTO;
import cn.edu.sdupsl.labor.dto.handbook.ValueAddedItemDTO;
import cn.edu.sdupsl.labor.entity.EvalGrade;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class HandbookDetailVO {

    private Long id;
    private Long studentId;
    private Long classId;
    private String semesterCode;
    private String semesterName;
    private String academicYear;
    private String semesterTermText;

    // 封面与只读学生档案信息（实时来自 sys_user/sys_class/sys_department）
    private String username;
    private String realName;
    private String deptName;
    private String majorName;
    private String className;
    private Integer classLifecycleStatus;

    // 模块一：理论学习评价（30分）
    private Integer theoryFinished;
    private String theoryScreenshotUrl;
    private String theoryEssay;
    private int theoryWordCount;

    // 模块二（一）：日常劳动（10分）
    private Long dailySourceLogId;
    private String dailyTitle;
    private String dailyEssay;
    private int dailyWordCount;
    private List<String> dailyImages;

    // 模块二（二）：服务劳动（10分）
    private Long serviceSourceLogId;
    private String serviceTitle;
    private String serviceEssay;
    private int serviceWordCount;
    private List<String> serviceImages;

    // 模块二（三）：专业劳动——我的实习故事（30分）
    private Long proSourceLogId;
    private String proStoryTitle;
    private String proStoryEssay;
    private int proWordCount;
    private List<ProImageAnchorDTO> proImages;

    // 模块三：个人增值评价（20分，上限10项）
    private List<ValueAddedItemDTO> valueAddedItems;
    private Map<String, Integer> valueAddedCounts;

    // 模块四：成绩总评（只读展示）
    private EvalGrade grade;

    // 状态与导出归档指纹
    private Integer submitStatus;
    private String submitStatusLabel;
    private String returnReason;
    private String contentHash;
    private String exportedDocxUrl;
    private String docxSha256;
    private LocalDateTime submittedAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }
    public String getSemesterCode() { return semesterCode; }
    public void setSemesterCode(String semesterCode) { this.semesterCode = semesterCode; }
    public String getSemesterName() { return semesterName; }
    public void setSemesterName(String semesterName) { this.semesterName = semesterName; }
    public String getAcademicYear() { return academicYear; }
    public void setAcademicYear(String academicYear) { this.academicYear = academicYear; }
    public String getSemesterTermText() { return semesterTermText; }
    public void setSemesterTermText(String semesterTermText) { this.semesterTermText = semesterTermText; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getRealName() { return realName; }
    public void setRealName(String realName) { this.realName = realName; }
    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }
    public String getMajorName() { return majorName; }
    public void setMajorName(String majorName) { this.majorName = majorName; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public Integer getClassLifecycleStatus() { return classLifecycleStatus; }
    public void setClassLifecycleStatus(Integer classLifecycleStatus) { this.classLifecycleStatus = classLifecycleStatus; }
    public Integer getTheoryFinished() { return theoryFinished; }
    public void setTheoryFinished(Integer theoryFinished) { this.theoryFinished = theoryFinished; }
    public String getTheoryScreenshotUrl() { return theoryScreenshotUrl; }
    public void setTheoryScreenshotUrl(String theoryScreenshotUrl) { this.theoryScreenshotUrl = theoryScreenshotUrl; }
    public String getTheoryEssay() { return theoryEssay; }
    public void setTheoryEssay(String theoryEssay) { this.theoryEssay = theoryEssay; }
    public int getTheoryWordCount() { return theoryWordCount; }
    public void setTheoryWordCount(int theoryWordCount) { this.theoryWordCount = theoryWordCount; }
    public Long getDailySourceLogId() { return dailySourceLogId; }
    public void setDailySourceLogId(Long dailySourceLogId) { this.dailySourceLogId = dailySourceLogId; }
    public String getDailyTitle() { return dailyTitle; }
    public void setDailyTitle(String dailyTitle) { this.dailyTitle = dailyTitle; }
    public String getDailyEssay() { return dailyEssay; }
    public void setDailyEssay(String dailyEssay) { this.dailyEssay = dailyEssay; }
    public int getDailyWordCount() { return dailyWordCount; }
    public void setDailyWordCount(int dailyWordCount) { this.dailyWordCount = dailyWordCount; }
    public List<String> getDailyImages() { return dailyImages; }
    public void setDailyImages(List<String> dailyImages) { this.dailyImages = dailyImages; }
    public Long getServiceSourceLogId() { return serviceSourceLogId; }
    public void setServiceSourceLogId(Long serviceSourceLogId) { this.serviceSourceLogId = serviceSourceLogId; }
    public String getServiceTitle() { return serviceTitle; }
    public void setServiceTitle(String serviceTitle) { this.serviceTitle = serviceTitle; }
    public String getServiceEssay() { return serviceEssay; }
    public void setServiceEssay(String serviceEssay) { this.serviceEssay = serviceEssay; }
    public int getServiceWordCount() { return serviceWordCount; }
    public void setServiceWordCount(int serviceWordCount) { this.serviceWordCount = serviceWordCount; }
    public List<String> getServiceImages() { return serviceImages; }
    public void setServiceImages(List<String> serviceImages) { this.serviceImages = serviceImages; }
    public Long getProSourceLogId() { return proSourceLogId; }
    public void setProSourceLogId(Long proSourceLogId) { this.proSourceLogId = proSourceLogId; }
    public String getProStoryTitle() { return proStoryTitle; }
    public void setProStoryTitle(String proStoryTitle) { this.proStoryTitle = proStoryTitle; }
    public String getProStoryEssay() { return proStoryEssay; }
    public void setProStoryEssay(String proStoryEssay) { this.proStoryEssay = proStoryEssay; }
    public int getProWordCount() { return proWordCount; }
    public void setProWordCount(int proWordCount) { this.proWordCount = proWordCount; }
    public List<ProImageAnchorDTO> getProImages() { return proImages; }
    public void setProImages(List<ProImageAnchorDTO> proImages) { this.proImages = proImages; }
    public List<ValueAddedItemDTO> getValueAddedItems() { return valueAddedItems; }
    public void setValueAddedItems(List<ValueAddedItemDTO> valueAddedItems) { this.valueAddedItems = valueAddedItems; }
    public Map<String, Integer> getValueAddedCounts() { return valueAddedCounts; }
    public void setValueAddedCounts(Map<String, Integer> valueAddedCounts) { this.valueAddedCounts = valueAddedCounts; }
    public EvalGrade getGrade() { return grade; }
    public void setGrade(EvalGrade grade) { this.grade = grade; }
    public Integer getSubmitStatus() { return submitStatus; }
    public void setSubmitStatus(Integer submitStatus) { this.submitStatus = submitStatus; }
    public String getSubmitStatusLabel() { return submitStatusLabel; }
    public void setSubmitStatusLabel(String submitStatusLabel) { this.submitStatusLabel = submitStatusLabel; }
    public String getReturnReason() { return returnReason; }
    public void setReturnReason(String returnReason) { this.returnReason = returnReason; }
    public String getContentHash() { return contentHash; }
    public void setContentHash(String contentHash) { this.contentHash = contentHash; }
    public String getExportedDocxUrl() { return exportedDocxUrl; }
    public void setExportedDocxUrl(String exportedDocxUrl) { this.exportedDocxUrl = exportedDocxUrl; }
    public String getDocxSha256() { return docxSha256; }
    public void setDocxSha256(String docxSha256) { this.docxSha256 = docxSha256; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
