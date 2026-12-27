package cn.edu.sdupsl.labor.dto.event;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StudentSignupRequest {

    @NotBlank(message = "联系电话不能为空")
    @Size(max = 20, message = "联系电话不能超过20位")
    private String contactPhone;

    private Map<String, String> extFormData = new HashMap<>();

    private List<SignupAttachmentDTO> attachments = new ArrayList<>();

    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }
    public Map<String, String> getExtFormData() { return extFormData; }
    public void setExtFormData(Map<String, String> extFormData) { this.extFormData = extFormData; }
    public List<SignupAttachmentDTO> getAttachments() { return attachments; }
    public void setAttachments(List<SignupAttachmentDTO> attachments) { this.attachments = attachments; }
}
