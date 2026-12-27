package cn.edu.sdupsl.labor.vo.teacher;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;

public class TeacherClassVO {

    private Long classId;
    private String className;
    private String majorName;
    private Long deptId;
    private String deptName;
    private Integer enrollYear;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate graduationDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate archiveExpireDate;

    private Integer lifecycleStatus;
    private String lifecycleStatusLabel;
    private String semesterCode;
    private Long studentCount;

    public Long getClassId() {
        return classId;
    }

    public void setClassId(Long classId) {
        this.classId = classId;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getMajorName() {
        return majorName;
    }

    public void setMajorName(String majorName) {
        this.majorName = majorName;
    }

    public Long getDeptId() {
        return deptId;
    }

    public void setDeptId(Long deptId) {
        this.deptId = deptId;
    }

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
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

    public LocalDate getArchiveExpireDate() {
        return archiveExpireDate;
    }

    public void setArchiveExpireDate(LocalDate archiveExpireDate) {
        this.archiveExpireDate = archiveExpireDate;
    }

    public Integer getLifecycleStatus() {
        return lifecycleStatus;
    }

    public void setLifecycleStatus(Integer lifecycleStatus) {
        this.lifecycleStatus = lifecycleStatus;
    }

    public String getLifecycleStatusLabel() {
        return lifecycleStatusLabel;
    }

    public void setLifecycleStatusLabel(String lifecycleStatusLabel) {
        this.lifecycleStatusLabel = lifecycleStatusLabel;
    }

    public String getSemesterCode() {
        return semesterCode;
    }

    public void setSemesterCode(String semesterCode) {
        this.semesterCode = semesterCode;
    }

    public Long getStudentCount() {
        return studentCount;
    }

    public void setStudentCount(Long studentCount) {
        this.studentCount = studentCount;
    }
}
