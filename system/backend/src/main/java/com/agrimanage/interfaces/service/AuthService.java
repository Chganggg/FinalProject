package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.BossSecondAuthRequest;
import com.agrimanage.interfaces.dto.ChangePasswordRequest;
import com.agrimanage.interfaces.dto.LoginRequest;
import com.agrimanage.interfaces.dto.LoginResponse;
import com.agrimanage.interfaces.dto.RefreshTokenRequest;
import com.agrimanage.interfaces.dto.RegisterRequest;
import com.agrimanage.interfaces.dto.UserResponse;

public interface AuthService {

    LoginResponse login(LoginRequest req);

    void logout(String username);

    LoginResponse refreshToken(RefreshTokenRequest req);

    UserResponse getCurrentUser(String username);

    void changePassword(String username, ChangePasswordRequest req);

    LoginResponse register(RegisterRequest req);

    void bossSecondAuth(BossSecondAuthRequest req);
}
