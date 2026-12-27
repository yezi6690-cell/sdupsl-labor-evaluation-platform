package cn.edu.sdupsl.labor.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class DepartmentSaveRequest {

    @NotBlank(message = "学院编码不能为空")
    @Size(max = 32, message = "学院编码不能超过32位")
    private String deptCode;

    @NotBlank(message = "学院名称不能为空")
    @Size(max = 64, message = "学院名称不能超过64位")
    private String deptName;

    @Size(max = 512, message = "官网通知栏URL不能超过512位")
    private String crawlListUrl;

    private Integer sortOrder = 0;

    public String getDeptCode() {
        return deptCode;
    }

    public void setDeptCode(String deptCode) {
        this.deptCode = deptCode;
    }

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
    }

    public String getCrawlListUrl() {
        return crawlListUrl;
    }

    public void setCrawlListUrl(String crawlListUrl) {
        this.crawlListUrl = crawlListUrl;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }
}
