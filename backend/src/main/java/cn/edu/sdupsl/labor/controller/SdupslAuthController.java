package cn.edu.sdupsl.labor.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.edu.sdupsl.labor.common.api.ApiResponse;
import cn.edu.sdupsl.labor.dto.auth.ChangePasswordRequest;
import cn.edu.sdupsl.labor.dto.auth.LoginRequest;
import cn.edu.sdupsl.labor.dto.auth.UpdateProfileRequest;
import cn.edu.sdupsl.labor.security.annotation.CheckClassActive;
import cn.edu.sdupsl.labor.service.AuthService;
import cn.edu.sdupsl.labor.vo.auth.LoginResponse;
import cn.edu.sdupsl.labor.vo.auth.MeResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class SdupslAuthController {

    private final AuthService sdupslAuthSvc;

    public SdupslAuthController(AuthService sdupslAuthSvc) {
        this.sdupslAuthSvc = sdupslAuthSvc;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> signIn(@Valid @RequestBody LoginRequest payload) {
        return ApiResponse.ok(sdupslAuthSvc.login(payload));
    }

    @SaCheckLogin
    @GetMapping("/me")
    public ApiResponse<MeResponse> currentProfile() {
        return ApiResponse.ok(sdupslAuthSvc.getCurrentUserDetail());
    }

    @SaCheckLogin
    @PutMapping("/password")
    public ApiResponse<Void> modifyPwd(@Valid @RequestBody ChangePasswordRequest payload) {
        sdupslAuthSvc.changePassword(payload);
        return ApiResponse.ok("密码修改成功", null);
    }

    @SaCheckLogin
    @CheckClassActive
    @PutMapping("/profile")
    public ApiResponse<Void> modifyArchiveProfile(@Valid @RequestBody UpdateProfileRequest payload) {
        sdupslAuthSvc.updateProfile(payload);
        return ApiResponse.ok("个人档案信息已更新", null);
    }

    @PostMapping("/logout")
    public ApiResponse<Void> signOut() {
        sdupslAuthSvc.logout();
        return ApiResponse.ok();
    }
}
