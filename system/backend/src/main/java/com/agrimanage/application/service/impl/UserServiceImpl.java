package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.audit.AuditService;
import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.RoleEntity;
import com.agrimanage.infrastructure.persistence.entity.UserEntity;
import com.agrimanage.infrastructure.persistence.entity.UserRoleEntity;
import com.agrimanage.infrastructure.persistence.repository.RoleRepository;
import com.agrimanage.infrastructure.persistence.repository.UserRepository;
import com.agrimanage.infrastructure.persistence.repository.UserRoleRepository;
import com.agrimanage.interfaces.dto.AssignRolesRequest;
import com.agrimanage.interfaces.dto.CreateUserRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.UpdateUserRequest;
import com.agrimanage.interfaces.dto.UserResponse;
import com.agrimanage.interfaces.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    @Override
    public PageResponse<UserResponse> listUsers(int page, int size) {
        Page<UserEntity> userPage = userRepository.findAll(PageRequest.of(page, size));
        List<UserResponse> content = userPage.getContent().stream()
                .map(this::toUserResponse)
                .collect(Collectors.toList());
        PageResponse<UserResponse> resp = new PageResponse<>();
        resp.setContent(content);
        resp.setPage(page);
        resp.setSize(size);
        resp.setTotalElements(userPage.getTotalElements());
        resp.setTotalPages(userPage.getTotalPages());
        return resp;
    }

    @Override
    @Transactional
    public UserResponse create(CreateUserRequest req) {
        if (userRepository.existsByUsername(req.getUsername())) {
            throw new BusinessException(409, "用户名已存在: " + req.getUsername());
        }

        UserEntity user = new UserEntity();
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setRealName(req.getRealName());
        user.setPhone(req.getPhone());
        user.setEmail(req.getEmail());
        user.setDepartment(req.getDepartment());
        user.setRegion(req.getRegion());
        user.setEnabled(true);
        user.setCreatedAt(LocalDateTime.now());
        userRepository.save(user);

        if (req.getRoles() != null && !req.getRoles().isEmpty()) {
            for (String roleName : req.getRoles()) {
                RoleEntity role = roleRepository.findByName(roleName)
                        .orElseThrow(() -> BusinessException.notFound("角色", roleName));
                UserRoleEntity ur = new UserRoleEntity();
                ur.setUserId(user.getId());
                ur.setRoleId(role.getId());
                userRoleRepository.save(ur);
            }
        }

        auditService.logCreate(getCurrentUsername(), "USER", String.valueOf(user.getId()),
                "创建用户: " + user.getUsername());

        List<String> roleNames = loadUserRoleNames(user.getId());
        return toUserResponse(user, roleNames);
    }

    @Override
    @Transactional
    public UserResponse update(Long id, UpdateUserRequest req) {
        UserEntity user = userRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("用户", id));

        if (req.getRealName() != null) user.setRealName(req.getRealName());
        if (req.getPhone() != null) user.setPhone(req.getPhone());
        if (req.getEmail() != null) user.setEmail(req.getEmail());
        if (req.getDepartment() != null) user.setDepartment(req.getDepartment());
        if (req.getRegion() != null) user.setRegion(req.getRegion());
        if (req.getEnabled() != null) user.setEnabled(req.getEnabled());
        userRepository.save(user);

        auditService.logUpdate(getCurrentUsername(), "USER", String.valueOf(id),
                "更新用户: " + user.getUsername());

        List<String> roleNames = loadUserRoleNames(user.getId());
        return toUserResponse(user, roleNames);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        UserEntity user = userRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("用户", id));

        userRoleRepository.deleteByUserId(id);
        userRepository.delete(user);

        auditService.logDelete(getCurrentUsername(), "USER", String.valueOf(id),
                "删除用户: " + user.getUsername());
    }

    @Override
    public UserResponse getById(Long id) {
        UserEntity user = userRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("用户", id));
        List<String> roleNames = loadUserRoleNames(user.getId());
        return toUserResponse(user, roleNames);
    }

    @Override
    @Transactional
    public void assignRoles(Long userId, AssignRolesRequest req) {
        userRepository.findById(userId)
                .orElseThrow(() -> BusinessException.notFound("用户", userId));

        for (Long roleId : req.getRoleIds()) {
            if (!roleRepository.existsById(roleId)) {
                throw BusinessException.notFound("角色", roleId);
            }
        }

        userRoleRepository.deleteByUserId(userId);

        for (Long roleId : req.getRoleIds()) {
            UserRoleEntity ur = new UserRoleEntity();
            ur.setUserId(userId);
            ur.setRoleId(roleId);
            userRoleRepository.save(ur);
        }

        auditService.logUpdate(getCurrentUsername(), "USER", String.valueOf(userId),
                "分配角色: " + req.getRoleIds());
    }

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private UserResponse toUserResponse(UserEntity user) {
        return toUserResponse(user, loadUserRoleNames(user.getId()));
    }

    private UserResponse toUserResponse(UserEntity user, List<String> roleNames) {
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

    private List<String> loadUserRoleNames(Long userId) {
        List<UserRoleEntity> userRoles = userRoleRepository.findByUserId(userId);
        return userRoles.stream()
                .map(ur -> roleRepository.findById(ur.getRoleId()))
                .filter(java.util.Optional::isPresent)
                .map(opt -> opt.get().getName())
                .collect(Collectors.toList());
    }
}
