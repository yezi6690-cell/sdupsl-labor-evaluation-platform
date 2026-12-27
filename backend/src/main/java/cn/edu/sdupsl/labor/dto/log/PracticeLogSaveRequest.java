package cn.edu.sdupsl.labor.dto.log;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PracticeLogSaveRequest {

    private String semesterCode;
    private Long linkedEventId;

    @NotBlank(message = "劳动分类不能为空")
    private String laborType;

    @NotBlank(message = "实践记录标题不能为空")
    @Size(max = 128, message = "标题不能超过128字符")
    private String title;

    @NotBlank(message = "实践正文内容不能为空")
    private String content;

    private List<String> imageUrls = new ArrayList<>();

    @NotNull(message = "实践日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate occurDate;

    @Size(max = 128)
    private String location;

    public String getSemesterCode() { return semesterCode; }
    public void setSemesterCode(String semesterCode) { this.semesterCode = semesterCode; }
    public Long getLinkedEventId() { return linkedEventId; }
    public void setLinkedEventId(Long linkedEventId) { this.linkedEventId = linkedEventId; }
    public String getLaborType() { return laborType; }
    public void setLaborType(String laborType) { this.laborType = laborType; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public List<String> getImageUrls() { return imageUrls; }
    public void setImageUrls(List<String> imageUrls) { this.imageUrls = imageUrls; }
    public LocalDate getOccurDate() { return occurDate; }
    public void setOccurDate(LocalDate occurDate) { this.occurDate = occurDate; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
}
