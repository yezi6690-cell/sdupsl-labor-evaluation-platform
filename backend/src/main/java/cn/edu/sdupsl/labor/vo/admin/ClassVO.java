package cn.edu.sdupsl.labor.vo.admin;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class ClassVO {

    private Long id;
    private Long deptId;
    private String deptName;
    private String majorName;
    private String className;
    private Integer enrollYear;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate graduationDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate archiveExpireDate;

    private Integer lifecycleStatus;
    private String lifecycleStatusLabel;
    private Long studentCount;
    private List<String> teacherNames;
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public Long getStudentCount() {
        return studentCount;
    }

    public void setStudentCount(Long studentCount) {
        this.studentCount = studentCount;
    }

    public List<String> getTeacherNames() {
        return teacherNames;
    }

    public void setTeacherNames(List<String> teacherNames) {
        this.teacherNames = teacherNames;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
