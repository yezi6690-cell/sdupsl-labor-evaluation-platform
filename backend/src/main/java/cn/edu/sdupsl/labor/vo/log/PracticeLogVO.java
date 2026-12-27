package cn.edu.sdupsl.labor.vo.log;

import cn.edu.sdupsl.labor.dto.log.StageUpdateItemDTO;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class PracticeLogVO {

    private Long id;
    private Long studentId;
    private String studentUsername;
    private String studentName;
    private Long classId;
    private String className;
    private String academicYear;
    private String semesterCode;
    private Long linkedEventId;
    private String linkedEventTitle;
    private String laborType;
    private String laborTypeLabel;
    private String title;
    private String content;
    private List<StageUpdateItemDTO> stageUpdates;
    private Integer wordCount;
    private List<String> imageUrls;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate occurDate;

    private String location;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public String getStudentUsername() { return studentUsername; }
    public void setStudentUsername(String studentUsername) { this.studentUsername = studentUsername; }
    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }
    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public String getAcademicYear() { return academicYear; }
    public void setAcademicYear(String academicYear) { this.academicYear = academicYear; }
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
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public List<StageUpdateItemDTO> getStageUpdates() { return stageUpdates; }
    public void setStageUpdates(List<StageUpdateItemDTO> stageUpdates) { this.stageUpdates = stageUpdates; }
    public Integer getWordCount() { return wordCount; }
    public void setWordCount(Integer wordCount) { this.wordCount = wordCount; }
    public List<String> getImageUrls() { return imageUrls; }
    public void setImageUrls(List<String> imageUrls) { this.imageUrls = imageUrls; }
    public LocalDate getOccurDate() { return occurDate; }
    public void setOccurDate(LocalDate occurDate) { this.occurDate = occurDate; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
