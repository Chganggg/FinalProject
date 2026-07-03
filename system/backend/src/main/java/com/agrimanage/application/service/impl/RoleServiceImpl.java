package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.audit.AuditService;
import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.RoleEntity;
import com.agrimanage.infrastructure.persistence.entity.RolePermissionEntity;
import com.agrimanage.infrastructure.persistence.repository.PermissionRepository;
import com.agrimanage.infrastructure.persistence.repository.RolePermissionRepository;
import com.agrimanage.infrastructure.persistence.repository.RoleRepository;
import com.agrimanage.interfaces.dto.AssignPermissionsRequest;
import com.agrimanage.interfaces.dto.CreateRoleRequest;
import com.agrimanage.interfaces.dto.RoleResponse;
import com.agrimanage.interfaces.dto.UpdateRoleRequest;
import com.agrimanage.interfaces.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {

    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final PermissionRepository permissionRepository;
    private final AuditService auditService;

    @Override
    public List<RoleResponse> listAll() {
        return roleRepository.findAll().stream()
                .map(this::toRoleResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public RoleResponse create(CreateRoleRequest req) {
        roleRepository.findByName(req.getName()).ifPresent(r -> {
            throw new BusinessException(409, "角色名称已存在: " + req.getName());
        });

        RoleEntity role = new RoleEntity();
        role.setName(req.getName());
        role.setDescription(req.getDescription());
        role.setCreatedAt(LocalDateTime.now());
        roleRepository.save(role);

        auditService.logCreate(getCurrentUsername(), "ROLE", String.valueOf(role.getId()),
                "创建角色: " + role.getName());

        return toRoleResponse(role);
    }

    @Override
    @Transactional
    public RoleResponse update(Long id, UpdateRoleRequest req) {
        RoleEntity role = roleRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("角色", id));

        if (req.getName() != null) {
            roleRepository.findByName(req.getName()).ifPresent(r -> {
                if (!r.getId().equals(id)) {
                    throw new BusinessException(409, "角色名称已存在: " + req.getName());
                }
            });
            role.setName(req.getName());
        }
        if (req.getDescription() != null) role.setDescription(req.getDescription());
        roleRepository.save(role);

        auditService.logUpdate(getCurrentUsername(), "ROLE", String.valueOf(id),
                "更新角色: " + role.getName());

        return toRoleResponse(role);
    }

    @Override
    @Transactional
    public void assignPermissions(Long roleId, AssignPermissionsRequest req) {
        roleRepository.findById(roleId)
                .orElseThrow(() -> BusinessException.notFound("角色", roleId));

        for (Long permId : req.getPermissionIds()) {
            if (!permissionRepository.existsById(permId)) {
                throw BusinessException.notFound("权限", permId);
            }
        }

        rolePermissionRepository.deleteByRoleId(roleId);

        for (Long permId : req.getPermissionIds()) {
            RolePermissionEntity rp = new RolePermissionEntity();
            rp.setRoleId(roleId);
            rp.setPermissionId(permId);
            rolePermissionRepository.save(rp);
        }

        auditService.logUpdate(getCurrentUsername(), "ROLE", String.valueOf(roleId),
                "分配权限: " + req.getPermissionIds());
    }

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private RoleResponse toRoleResponse(RoleEntity role) {
        RoleResponse resp = new RoleResponse();
        resp.setId(role.getId());
        resp.setName(role.getName());
        resp.setDescription(role.getDescription());
        resp.setCreatedAt(role.getCreatedAt());
        return resp;
    }
}
