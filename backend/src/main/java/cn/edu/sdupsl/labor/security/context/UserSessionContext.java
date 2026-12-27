package cn.edu.sdupsl.labor.security.context;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 写入 Sa-Token Redis Session 的用户权限与多班级绑定上下文
 */
public class UserSessionContext implements Serializable {

    private Long userId;
    private String username;
    private String realName;
    private String roleType;
    private Long deptId;
    private Long classId;

    /**
     * 教师在各学期绑定的班级ID映射：semesterCode -> List<classId>
     */
    private Map<String, List<Long>> semesterClassMap = new HashMap<>();

    /**
     * 教师全量有效绑定班级ID列表
     */
    private List<Long> allAllowedClassIds = new ArrayList<>();

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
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

    public Long getDeptId() {
        return deptId;
    }

    public void setDeptId(Long deptId) {
        this.deptId = deptId;
    }

    public Long getClassId() {
        return classId;
    }

    public void setClassId(Long classId) {
        this.classId = classId;
    }

    public Map<String, List<Long>> getSemesterClassMap() {
        return semesterClassMap;
    }

    public void setSemesterClassMap(Map<String, List<Long>> semesterClassMap) {
        this.semesterClassMap = semesterClassMap;
    }

    public List<Long> getAllAllowedClassIds() {
        return allAllowedClassIds;
    }

    public void setAllAllowedClassIds(List<Long> allAllowedClassIds) {
        this.allAllowedClassIds = allAllowedClassIds;
    }
}
