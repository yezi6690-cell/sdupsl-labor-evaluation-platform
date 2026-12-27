package cn.edu.sdupsl.labor.dto.log;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class StageUpdateItemDTO implements Serializable {

    private String stageId;
    private String createdAt;
    private String note;
    private List<String> images = new ArrayList<>();

    public String getStageId() { return stageId; }
    public void setStageId(String stageId) { this.stageId = stageId; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public List<String> getImages() { return images; }
    public void setImages(List<String> images) { this.images = images; }
}
