package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.AssignPermissionsRequest;
import com.agrimanage.interfaces.dto.CreateRoleRequest;
import com.agrimanage.interfaces.dto.RoleResponse;
import com.agrimanage.interfaces.dto.UpdateRoleRequest;
import com.agrimanage.interfaces.rest.RoleApi;
import com.agrimanage.interfaces.service.RoleService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class RoleController implements RoleApi {
    private final RoleService roleService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<List<RoleResponse>> list() {
        return ApiResult.ok(roleService.listAll());
    }

    @Override
    public ApiResult<RoleResponse> create(CreateRoleRequest request) {
        return ApiResult.ok(roleService.create(request));
    }

    @Override
    public ApiResult<RoleResponse> update(Long id, UpdateRoleRequest request) {
        return ApiResult.ok(roleService.update(id, request));
    }

    @Override
    public ApiResult<Void> assignPermissions(Long id, AssignPermissionsRequest request) {
        roleService.assignPermissions(id, request);
        return ApiResult.ok(null);
    }
}
