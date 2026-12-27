package cn.edu.sdupsl.labor.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SemesterSaveRequest {

    @NotBlank(message = "学期编码不能为空，例如 2026-2027-1")
    @Size(max = 16, message = "学期编码不能超过16位")
    private String semesterCode;

    @NotBlank(message = "学期名称不能为空")
    @Size(max = 64, message = "学期名称不能超过64位")
    private String semesterName;

    @NotBlank(message = "学年不能为空，例如 2026-2027")
    @Size(max = 9, message = "学年长度不能超过9位")
    private String academicYear;

    private Integer isCurrent = 0;

    public String getSemesterCode() {
        return semesterCode;
    }

    public void setSemesterCode(String semesterCode) {
        this.semesterCode = semesterCode;
    }

    public String getSemesterName() {
        return semesterName;
    }

    public void setSemesterName(String semesterName) {
        this.semesterName = semesterName;
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public void setAcademicYear(String academicYear) {
        this.academicYear = academicYear;
    }

    public Integer getIsCurrent() {
        return isCurrent;
    }

    public void setIsCurrent(Integer isCurrent) {
        this.isCurrent = isCurrent;
    }
}
