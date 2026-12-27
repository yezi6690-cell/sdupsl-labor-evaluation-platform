package cn.edu.sdupsl.labor.vo.auth;

import cn.edu.sdupsl.labor.entity.SysSemester;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.util.List;

public class MeResponse {

    private Long id;
    private String username;
    private String realName;
    private String roleType;
    private String roleLabel;
    private Long deptId;
    private String deptName;
    private Long classId;
    private String className;
    private String phone;
    private String avatarUrl;
    private Integer mustChangePwd;
    private Integer status;

    private SysSemester currentSemester;
    private List<SysSemester> allSemesters;

    /**
     * STUDENT 角色专属：所属班级及生命周期状态详情
     */
    private StudentClassInfo studentClass;

    /**
     * TEACHER 角色专属：当前学期及历史学期绑定的授课班级列表
     */
    private List<AllowedClassVO> allowedClasses;

    public static class StudentClassInfo {
        private Long classId;
        private String className;
        private String majorName;
        private Integer enrollYear;
        @JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate graduationDate;
        @JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate archiveExpireDate;
        private Integer lifecycleStatus;
        private String lifecycleStatusLabel;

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
    }

    public static class AllowedClassVO {
        private Long classId;
        private String className;
        private String majorName;
        private Long deptId;
        private String deptName;
        private Integer enrollYear;
        private Integer lifecycleStatus;
        private String lifecycleStatusLabel;
        private String semesterCode;
        private Boolean currentSemester;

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

        public Boolean getCurrentSemester() {
            return currentSemester;
        }

        public void setCurrentSemester(Boolean currentSemester) {
            this.currentSemester = currentSemester;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getRoleType() {
        return roleType;
    }

    public void setRoleType(String roleType) {
        this.roleType = roleType;
    }

    public String getRoleLabel() {
        return roleLabel;
    }

    public void setRoleLabel(String roleLabel) {
        this.roleLabel = roleLabel;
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

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public Integer getMustChangePwd() {
        return mustChangePwd;
    }

    public void setMustChangePwd(Integer mustChangePwd) {
        this.mustChangePwd = mustChangePwd;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public SysSemester getCurrentSemester() {
        return currentSemester;
    }

    public void setCurrentSemester(SysSemester currentSemester) {
        this.currentSemester = currentSemester;
    }

    public List<SysSemester> getAllSemesters() {
        return allSemesters;
    }

    public void setAllSemesters(List<SysSemester> allSemesters) {
        this.allSemesters = allSemesters;
    }

    public StudentClassInfo getStudentClass() {
        return studentClass;
    }

    public void setStudentClass(StudentClassInfo studentClass) {
        this.studentClass = studentClass;
    }

    public List<AllowedClassVO> getAllowedClasses() {
        return allowedClasses;
    }

    public void setAllowedClasses(List<AllowedClassVO> allowedClasses) {
        this.allowedClasses = allowedClasses;
    }
}
