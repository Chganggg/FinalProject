package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.BossSecondAuthRequest;
import com.agrimanage.interfaces.dto.ChangePasswordRequest;
import com.agrimanage.interfaces.dto.LoginRequest;
import com.agrimanage.interfaces.dto.LoginResponse;
import com.agrimanage.interfaces.dto.RefreshTokenRequest;
import com.agrimanage.interfaces.dto.RegisterRequest;
import com.agrimanage.interfaces.dto.UserResponse;
import com.agrimanage.interfaces.rest.AuthApi;
import com.agrimanage.interfaces.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AuthController implements AuthApi {
    private final AuthService authService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<LoginResponse> login(LoginRequest request) {
        return ApiResult.ok(authService.login(request));
    }

    @Override
    public ApiResult<Void> logout() {
        authService.logout(getCurrentUsername());
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<LoginResponse> refreshToken(RefreshTokenRequest request) {
        return ApiResult.ok(authService.refreshToken(request));
    }

    @Override
    public ApiResult<UserResponse> me() {
        return ApiResult.ok(authService.getCurrentUser(getCurrentUsername()));
    }

    @Override
    public ApiResult<Void> changePassword(ChangePasswordRequest request) {
        authService.changePassword(getCurrentUsername(), request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<LoginResponse> register(RegisterRequest request) {
        return ApiResult.ok(authService.register(request));
    }

    @Override
    public ApiResult<Void> bossSecondAuth(BossSecondAuthRequest request) {
        authService.bossSecondAuth(request);
        return ApiResult.ok(null);
    }
}
