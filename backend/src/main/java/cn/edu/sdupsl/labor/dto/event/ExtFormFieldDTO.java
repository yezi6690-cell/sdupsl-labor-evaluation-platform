package cn.edu.sdupsl.labor.dto.event;

import java.io.Serializable;
import java.util.List;

/**
 * 动态扩展报名表单字段定义：TEXT(文本) / SELECT(下拉单选) / FILE(附件上传)
 */
public class ExtFormFieldDTO implements Serializable {

    private String fieldKey;
    private String label;
    private String fieldType;
    private Boolean required;
    private List<String> options;

    public String getFieldKey() { return fieldKey; }
    public void setFieldKey(String fieldKey) { this.fieldKey = fieldKey; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getFieldType() { return fieldType; }
    public void setFieldType(String fieldType) { this.fieldType = fieldType; }
    public Boolean getRequired() { return required; }
    public void setRequired(Boolean required) { this.required = required; }
    public List<String> getOptions() { return options; }
    public void setOptions(List<String> options) { this.options = options; }
}
