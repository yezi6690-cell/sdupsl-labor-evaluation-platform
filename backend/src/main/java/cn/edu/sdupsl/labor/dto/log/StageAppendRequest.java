package cn.edu.sdupsl.labor.dto.log;

import jakarta.validation.constraints.NotBlank;

import java.util.ArrayList;
import java.util.List;

public class StageAppendRequest {

    @NotBlank(message = "阶段进展随笔不能为空")
    private String note;

    private List<String> images = new ArrayList<>();

    /**
     * 是否同步追加合并至主正文与主图片列表并重算纯文字字数
     */
    private Boolean appendToMainContent = Boolean.TRUE;

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public List<String> getImages() { return images; }
    public void setImages(List<String> images) { this.images = images; }
    public Boolean getAppendToMainContent() { return appendToMainContent; }
    public void setAppendToMainContent(Boolean appendToMainContent) { this.appendToMainContent = appendToMainContent; }
}
