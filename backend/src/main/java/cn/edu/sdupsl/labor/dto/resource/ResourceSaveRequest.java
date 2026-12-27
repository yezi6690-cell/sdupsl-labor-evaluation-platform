package cn.edu.sdupsl.labor.dto.resource;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public class ResourceSaveRequest {

    private String semesterCode;

    @NotBlank(message = "资源类型不能为空（VIDEO_LINK 或 FILE）")
    private String resType;

    @NotBlank(message = "资源标题不能为空")
    private String title;

    private String description;

    @NotBlank(message = "资源链接或课件地址不能为空")
    private String url;

    private String fileExt;

    private Long fileSize;

    @NotEmpty(message = "请至少选择一个授课班级")
    private List<Long> targetClassIds;

    private Integer isRequired;

    private Integer status;

    public String getSemesterCode() { return semesterCode; }
    public void setSemesterCode(String semesterCode) { this.semesterCode = semesterCode; }
    public String getResType() { return resType; }
    public void setResType(String resType) { this.resType = resType; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public String getFileExt() { return fileExt; }
    public void setFileExt(String fileExt) { this.fileExt = fileExt; }
    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
    public List<Long> getTargetClassIds() { return targetClassIds; }
    public void setTargetClassIds(List<Long> targetClassIds) { this.targetClassIds = targetClassIds; }
    public Integer getIsRequired() { return isRequired; }
    public void setIsRequired(Integer isRequired) { this.isRequired = isRequired; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
