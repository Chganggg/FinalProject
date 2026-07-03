package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.audit.AuditService;
import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.RoleEntity;
import com.agrimanage.infrastructure.persistence.entity.SystemRuleEntity;
import com.agrimanage.infrastructure.persistence.entity.UserEntity;
import com.agrimanage.infrastructure.persistence.entity.UserRoleEntity;
import com.agrimanage.infrastructure.persistence.repository.RoleRepository;
import com.agrimanage.infrastructure.persistence.repository.SystemRuleRepository;
import com.agrimanage.infrastructure.persistence.repository.UserRepository;
import com.agrimanage.infrastructure.persistence.repository.UserRoleRepository;
import com.agrimanage.infrastructure.security.JwtTokenProvider;
import com.agrimanage.interfaces.dto.BossSecondAuthRequest;
import com.agrimanage.interfaces.dto.ChangePasswordRequest;
import com.agrimanage.interfaces.dto.LoginRequest;
import com.agrimanage.interfaces.dto.LoginResponse;
import com.agrimanage.interfaces.dto.RefreshTokenRequest;
import com.agrimanage.interfaces.dto.UserResponse;
import com.agrimanage.interfaces.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;
    private final SystemRuleRepository systemRuleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuditService auditService;

    @Override
    public LoginResponse login(LoginRequest req) {
        UserEntity user = userRepository.findByUsername(req.getUsername())
                .orElseThrow(() -> new BusinessException(401, "用户名或密码错误"));

        if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            throw new BusinessException(401, "用户名或密码错误");
        }

        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new BusinessException(403, "账号已被禁用，请联系管理员");
        }

        List<String> roles = loadUserRoleNames(user.getId());

        String token = jwtTokenProvider.generateToken(user.getUsername(), roles);
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getUsername());

        auditService.log(user.getUsername(), "LOGIN", "USER", String.valueOf(user.getId()),
                "用户登录成功", null);

        LoginResponse resp = new LoginResponse();
        resp.setToken(token);
        resp.setRefreshToken(refreshToken);
        resp.setUsername(user.getUsername());
        resp.setRealName(user.getRealName());
        resp.setRoles(roles);
        return resp;
    }

    @Override
    public void logout(String username) {
        auditService.log(username, "LOGOUT", "USER", null, "用户登出", null);
    }

    @Override
    public LoginResponse refreshToken(RefreshTokenRequest req) {
        if (!jwtTokenProvider.validateToken(req.getRefreshToken())) {
            throw new BusinessException(401, "刷新令牌无效或已过期");
        }

        String username = jwtTokenProvider.getUsername(req.getRefreshToken());
        UserEntity user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(401, "用户不存在"));

        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new BusinessException(403, "账号已被禁用");
        }

        List<String> roles = loadUserRoleNames(user.getId());

        String newToken = jwtTokenProvider.generateToken(username, roles);
        String newRefreshToken = jwtTokenProvider.generateRefreshToken(username);

        LoginResponse resp = new LoginResponse();
        resp.setToken(newToken);
        resp.setRefreshToken(newRefreshToken);
        resp.setUsername(user.getUsername());
        resp.setRealName(user.getRealName());
        resp.setRoles(roles);
        return resp;
    }

    @Override
    public UserResponse getCurrentUser(String username) {
        UserEntity user = userRepository.findByUsername(username)
                .orElseThrow(() -> BusinessException.notFound("用户", username));
        List<String> roleNames = loadUserRoleNames(user.getId());

        UserResponse resp = new UserResponse();
        resp.setId(user.getId());
        resp.setUsername(user.getUsername());
        resp.setRealName(user.getRealName());
        resp.setPhone(user.getPhone());
        resp.setEmail(user.getEmail());
        resp.setDepartment(user.getDepartment());
        resp.setRegion(user.getRegion());
        resp.setEnabled(user.getEnabled());
        resp.setRoles(roleNames);
        resp.setCreatedAt(user.getCreatedAt());
        return resp;
    }

    @Override
    @Transactional
    public void changePassword(String username, ChangePasswordRequest req) {
        UserEntity user = userRepository.findByUsername(username)
                .orElseThrow(() -> BusinessException.notFound("用户", username));

        if (!passwordEncoder.matches(req.getOldPassword(), user.getPassword())) {
            throw new BusinessException(400, "旧密码不正确");
        }

        if (req.getOldPassword().equals(req.getNewPassword())) {
            throw new BusinessException(400, "新密码不能与旧密码相同");
        }

        user.setPassword(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(user);

        auditService.log(username, "CHANGE_PASSWORD", "USER", String.valueOf(user.getId()),
                "修改密码", null);
    }

    @Override
    public void bossSecondAuth(BossSecondAuthRequest req) {
        SystemRuleEntity rule = systemRuleRepository.findByRuleKey("BOSS_SECOND_PASSWORD")
                .orElseThrow(() -> new BusinessException(500, "系统未配置老板二级密码，请联系管理员"));

        if (!passwordEncoder.matches(req.getSecondPassword(), rule.getRuleValue())) {
            throw new BusinessException(403, "二级密码验证失败");
        }

        String username = getCurrentUsername();
        auditService.log(username, "BOSS_SECOND_AUTH", "SYSTEM", null,
                "老板二级密码验证通过", null);
    }

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private List<String> loadUserRoleNames(Long userId) {
        List<UserRoleEntity> userRoles = userRoleRepository.findByUserId(userId);
        return userRoles.stream()
                .map(ur -> roleRepository.findById(ur.getRoleId()))
                .filter(java.util.Optional::isPresent)
                .map(opt -> opt.get().getName())
                .collect(Collectors.toList());
    }
}
