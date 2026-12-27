package cn.edu.sdupsl.labor.vo.handbook;

public class HandbookViolationVO {

    private String section;
    private int stepIndex;
    private String field;
    private String message;

    public HandbookViolationVO() {}

    public HandbookViolationVO(String section, int stepIndex, String field, String message) {
        this.section = section;
        this.stepIndex = stepIndex;
        this.field = field;
        this.message = message;
    }

    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }
    public int getStepIndex() { return stepIndex; }
    public void setStepIndex(int stepIndex) { this.stepIndex = stepIndex; }
    public String getField() { return field; }
    public void setField(String field) { this.field = field; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
