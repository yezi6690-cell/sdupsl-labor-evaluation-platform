package cn.edu.sdupsl.labor.vo.auth;

public class LoginResponse {

    private String tokenName;
    private String tokenValue;
    private Long userId;
    private String username;
    private String realName;
    private String roleType;
    private Integer mustChangePwd;

    public String getTokenName() {
        return tokenName;
    }

    public void setTokenName(String tokenName) {
        this.tokenName = tokenName;
    }

    public String getTokenValue() {
        return tokenValue;
    }

    public void setTokenValue(String tokenValue) {
        this.tokenValue = tokenValue;
    }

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

    public Integer getMustChangePwd() {
        return mustChangePwd;
    }

    public void setMustChangePwd(Integer mustChangePwd) {
        this.mustChangePwd = mustChangePwd;
    }
}
