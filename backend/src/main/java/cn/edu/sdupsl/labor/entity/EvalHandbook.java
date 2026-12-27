package cn.edu.sdupsl.labor.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;
import java.time.LocalDateTime;

@TableName("eval_handbook")
public class EvalHandbook implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long studentId;
    private Long classId;
    private String semesterCode;

    private Integer theoryFinished;
    private String theoryScreenshotUrl;
    private String theoryEssay;

    private Long dailySourceLogId;
    private String dailyTitle;
    private String dailyEssay;
    private String dailyImages;

    private Long serviceSourceLogId;
    private String serviceTitle;
    private String serviceEssay;
    private String serviceImages;

    private Long proSourceLogId;
    private String proStoryTitle;
    private String proStoryEssay;
    private String proImages;

    private Integer submitStatus;
    private String returnReason;
    private String contentHash;
    private String exportedDocxUrl;
    private String docxSha256;
    private LocalDateTime submittedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }
    public String getSemesterCode() { return semesterCode; }
    public void setSemesterCode(String semesterCode) { this.semesterCode = semesterCode; }
    public Integer getTheoryFinished() { return theoryFinished; }
    public void setTheoryFinished(Integer theoryFinished) { this.theoryFinished = theoryFinished; }
    public String getTheoryScreenshotUrl() { return theoryScreenshotUrl; }
    public void setTheoryScreenshotUrl(String theoryScreenshotUrl) { this.theoryScreenshotUrl = theoryScreenshotUrl; }
    public String getTheoryEssay() { return theoryEssay; }
    public void setTheoryEssay(String theoryEssay) { this.theoryEssay = theoryEssay; }
    public Long getDailySourceLogId() { return dailySourceLogId; }
    public void setDailySourceLogId(Long dailySourceLogId) { this.dailySourceLogId = dailySourceLogId; }
    public String getDailyTitle() { return dailyTitle; }
    public void setDailyTitle(String dailyTitle) { this.dailyTitle = dailyTitle; }
    public String getDailyEssay() { return dailyEssay; }
    public void setDailyEssay(String dailyEssay) { this.dailyEssay = dailyEssay; }
    public String getDailyImages() { return dailyImages; }
    public void setDailyImages(String dailyImages) { this.dailyImages = dailyImages; }
    public Long getServiceSourceLogId() { return serviceSourceLogId; }
    public void setServiceSourceLogId(Long serviceSourceLogId) { this.serviceSourceLogId = serviceSourceLogId; }
    public String getServiceTitle() { return serviceTitle; }
    public void setServiceTitle(String serviceTitle) { this.serviceTitle = serviceTitle; }
    public String getServiceEssay() { return serviceEssay; }
    public void setServiceEssay(String serviceEssay) { this.serviceEssay = serviceEssay; }
    public String getServiceImages() { return serviceImages; }
    public void setServiceImages(String serviceImages) { this.serviceImages = serviceImages; }
    public Long getProSourceLogId() { return proSourceLogId; }
    public void setProSourceLogId(Long proSourceLogId) { this.proSourceLogId = proSourceLogId; }
    public String getProStoryTitle() { return proStoryTitle; }
    public void setProStoryTitle(String proStoryTitle) { this.proStoryTitle = proStoryTitle; }
    public String getProStoryEssay() { return proStoryEssay; }
    public void setProStoryEssay(String proStoryEssay) { this.proStoryEssay = proStoryEssay; }
    public String getProImages() { return proImages; }
    public void setProImages(String proImages) { this.proImages = proImages; }
    public Integer getSubmitStatus() { return submitStatus; }
    public void setSubmitStatus(Integer submitStatus) { this.submitStatus = submitStatus; }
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
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
