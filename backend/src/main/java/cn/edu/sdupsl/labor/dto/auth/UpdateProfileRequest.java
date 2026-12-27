package cn.edu.sdupsl.labor.dto.auth;

import jakarta.validation.constraints.Size;

public class UpdateProfileRequest {

    @Size(max = 20, message = "手机号码长度不能超过20位")
    private String phone;

    @Size(max = 512, message = "头像URL过长")
    private String avatarUrl;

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
}
