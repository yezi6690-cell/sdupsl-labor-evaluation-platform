package cn.edu.sdupsl.labor.dto.admin;

import jakarta.validation.constraints.NotBlank;

import java.util.ArrayList;
import java.util.List;

public class TeacherClassBindRequest {

    @NotBlank(message = "学期编码不能为空")
    private String semesterCode;

    private List<Long> classIds = new ArrayList<>();

    public String getSemesterCode() {
        return semesterCode;
    }

    public void setSemesterCode(String semesterCode) {
        this.semesterCode = semesterCode;
    }

    public List<Long> getClassIds() {
        return classIds;
    }

    public void setClassIds(List<Long> classIds) {
        this.classIds = classIds;
    }
}
