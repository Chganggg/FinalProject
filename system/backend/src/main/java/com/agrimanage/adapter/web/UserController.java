package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.AssignRolesRequest;
import com.agrimanage.interfaces.dto.CreateUserRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.UpdateUserRequest;
import com.agrimanage.interfaces.dto.UserResponse;
import com.agrimanage.interfaces.rest.UserApi;
import com.agrimanage.interfaces.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class UserController implements UserApi {
    private final UserService userService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<PageResponse<UserResponse>> list(int page, int size) {
        return ApiResult.ok(userService.listUsers(page, size));
    }

    @Override
    public ApiResult<UserResponse> create(CreateUserRequest request) {
        return ApiResult.ok(userService.create(request));
    }

    @Override
    public ApiResult<UserResponse> update(Long id, UpdateUserRequest request) {
        return ApiResult.ok(userService.update(id, request));
    }

    @Override
    public ApiResult<Void> delete(Long id) {
        userService.delete(id);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<UserResponse> getById(Long id) {
        return ApiResult.ok(userService.getById(id));
    }

    @Override
    public ApiResult<Void> assignRoles(Long id, AssignRolesRequest request) {
        userService.assignRoles(id, request);
        return ApiResult.ok(null);
    }
}
