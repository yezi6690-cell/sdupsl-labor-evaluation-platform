package cn.edu.sdupsl.labor.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class UserSaveRequest {

    @NotBlank(message = "登录账号（学号/工号）不能为空")
    @Size(max = 32, message = "登录账号不能超过32位")
    private String username;

    @NotBlank(message = "真实姓名不能为空")
    @Size(max = 32, message = "真实姓名不能超过32位")
    private String realName;

    @NotBlank(message = "角色类型不能为空")
    private String roleType;

    private Long deptId;

    private Long classId;

    @Size(max = 20, message = "手机号不能超过20位")
    private String phone;

    /**
     * 新增用户时可选自定义初始密码；留空则按系统规则自动生成初始密码
     */
    private String initialPassword;

    private Integer status = 1;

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

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getInitialPassword() {
        return initialPassword;
    }

    public void setInitialPassword(String initialPassword) {
        this.initialPassword = initialPassword;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
