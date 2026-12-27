package cn.edu.sdupsl.labor.dto.handbook;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public class ImportLogToHandbookRequest {

    @NotNull(message = "请选择要载入的平时实践记录")
    private Long logId;

    @NotBlank(message = "目标手册板块不能为空（DAILY / SERVICE / PRO）")
    private String targetSection;

    private List<String> selectedImages;

    public Long getLogId() { return logId; }
    public void setLogId(Long logId) { this.logId = logId; }
    public String getTargetSection() { return targetSection; }
    public void setTargetSection(String targetSection) { this.targetSection = targetSection; }
    public List<String> getSelectedImages() { return selectedImages; }
    public void setSelectedImages(List<String> selectedImages) { this.selectedImages = selectedImages; }
}
