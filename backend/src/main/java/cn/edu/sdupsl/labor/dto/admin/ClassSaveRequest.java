package cn.edu.sdupsl.labor.dto.admin;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class ClassSaveRequest {

    @NotNull(message = "所属学院不能为空")
    private Long deptId;

    @NotBlank(message = "专业名称不能为空")
    @Size(max = 64, message = "专业名称不能超过64位")
    private String majorName;

    @NotBlank(message = "班级全称不能为空")
    @Size(max = 64, message = "班级全称不能超过64位")
    private String className;

    @NotNull(message = "入学年份不能为空")
    private Integer enrollYear;

    @NotNull(message = "预计毕业日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate graduationDate;

    private Integer lifecycleStatus = 1;

    public Long getDeptId() {
        return deptId;
    }

    public void setDeptId(Long deptId) {
        this.deptId = deptId;
    }

    public String getMajorName() {
        return majorName;
    }

    public void setMajorName(String majorName) {
        this.majorName = majorName;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public Integer getEnrollYear() {
        return enrollYear;
    }

    public void setEnrollYear(Integer enrollYear) {
        this.enrollYear = enrollYear;
    }

    public LocalDate getGraduationDate() {
        return graduationDate;
    }

    public void setGraduationDate(LocalDate graduationDate) {
        this.graduationDate = graduationDate;
    }

    public Integer getLifecycleStatus() {
        return lifecycleStatus;
    }

    public void setLifecycleStatus(Integer lifecycleStatus) {
        this.lifecycleStatus = lifecycleStatus;
    }
}
