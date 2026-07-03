package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.AssignRolesRequest;
import com.agrimanage.interfaces.dto.CreateUserRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.UpdateUserRequest;
import com.agrimanage.interfaces.dto.UserResponse;

public interface UserService {

    PageResponse<UserResponse> listUsers(int page, int size);

    UserResponse create(CreateUserRequest req);

    UserResponse update(Long id, UpdateUserRequest req);

    void delete(Long id);

    UserResponse getById(Long id);

    void assignRoles(Long userId, AssignRolesRequest req);
}
