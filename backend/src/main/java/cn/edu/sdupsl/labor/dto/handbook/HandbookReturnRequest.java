package cn.edu.sdupsl.labor.dto.handbook;

import jakarta.validation.constraints.NotBlank;

public class HandbookReturnRequest {

    @NotBlank(message = "退回修改原因不能为空")
    private String returnReason;

    public String getReturnReason() { return returnReason; }
    public void setReturnReason(String returnReason) { this.returnReason = returnReason; }
}
