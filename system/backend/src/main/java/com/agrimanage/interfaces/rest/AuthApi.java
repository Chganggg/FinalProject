package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.BossSecondAuthRequest;
import com.agrimanage.interfaces.dto.ChangePasswordRequest;
import com.agrimanage.interfaces.dto.LoginRequest;
import com.agrimanage.interfaces.dto.LoginResponse;
import com.agrimanage.interfaces.dto.RefreshTokenRequest;
import com.agrimanage.interfaces.dto.RegisterRequest;
import com.agrimanage.interfaces.dto.UserResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/auth")
public interface AuthApi {

    @PostMapping("/login")
    ApiResult<LoginResponse> login(@Valid @RequestBody LoginRequest request);

    @PostMapping("/logout")
    ApiResult<Void> logout();

    @PostMapping("/refresh-token")
    ApiResult<LoginResponse> refreshToken(@Valid @RequestBody RefreshTokenRequest request);

    @GetMapping("/me")
    ApiResult<UserResponse> me();

    @PostMapping("/change-password")
    ApiResult<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request);

    @PostMapping("/register")
    ApiResult<LoginResponse> register(@Valid @RequestBody RegisterRequest request);

    @PostMapping("/boss-second-auth")
    ApiResult<Void> bossSecondAuth(@Valid @RequestBody BossSecondAuthRequest request);
}
