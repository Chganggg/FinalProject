package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.AssignPermissionsRequest;
import com.agrimanage.interfaces.dto.CreateRoleRequest;
import com.agrimanage.interfaces.dto.RoleResponse;
import com.agrimanage.interfaces.dto.UpdateRoleRequest;
import java.util.List;

public interface RoleService {

    List<RoleResponse> listAll();

    RoleResponse create(CreateRoleRequest req);

    RoleResponse update(Long id, UpdateRoleRequest req);

    void assignPermissions(Long roleId, AssignPermissionsRequest req);
}
