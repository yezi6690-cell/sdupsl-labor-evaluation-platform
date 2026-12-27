package cn.edu.sdupsl.labor.vo.admin;

import java.time.LocalDateTime;
import java.util.List;

public class UserVO {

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
    private List<Long> boundClassIds;
    private List<String> boundClassNames;
    private LocalDateTime createdAt;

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

    public List<Long> getBoundClassIds() {
        return boundClassIds;
    }

    public void setBoundClassIds(List<Long> boundClassIds) {
        this.boundClassIds = boundClassIds;
    }

    public List<String> getBoundClassNames() {
        return boundClassNames;
    }

    public void setBoundClassNames(List<String> boundClassNames) {
        this.boundClassNames = boundClassNames;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
