package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.AssignPermissionsRequest;
import com.agrimanage.interfaces.dto.CreateRoleRequest;
import com.agrimanage.interfaces.dto.RoleResponse;
import com.agrimanage.interfaces.dto.UpdateRoleRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/roles")
public interface RoleApi {

    @GetMapping
    ApiResult<List<RoleResponse>> list();

    @PostMapping
    ApiResult<RoleResponse> create(@Valid @RequestBody CreateRoleRequest request);

    @PutMapping("/{id}")
    ApiResult<RoleResponse> update(@PathVariable @NotNull Long id, @Valid @RequestBody UpdateRoleRequest request);

    @PostMapping("/{id}/permissions")
    ApiResult<Void> assignPermissions(@PathVariable @NotNull Long id, @Valid @RequestBody AssignPermissionsRequest request);
}
