package cn.edu.sdupsl.labor.dto.event;

import java.io.Serializable;

public class SignupAttachmentDTO implements Serializable {

    private String fieldKey;
    private String originalName;
    private String objectKey;
    private String url;

    public String getFieldKey() { return fieldKey; }
    public void setFieldKey(String fieldKey) { this.fieldKey = fieldKey; }
    public String getOriginalName() { return originalName; }
    public void setOriginalName(String originalName) { this.originalName = originalName; }
    public String getObjectKey() { return objectKey; }
    public void setObjectKey(String objectKey) { this.objectKey = objectKey; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
}
