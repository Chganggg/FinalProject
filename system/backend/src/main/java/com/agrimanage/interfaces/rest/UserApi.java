package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.AssignRolesRequest;
import com.agrimanage.interfaces.dto.CreateUserRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.UpdateUserRequest;
import com.agrimanage.interfaces.dto.UserResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RequestMapping("/api/users")
public interface UserApi {

    @GetMapping
    ApiResult<PageResponse<UserResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @PostMapping
    ApiResult<UserResponse> create(@Valid @RequestBody CreateUserRequest request);

    @PutMapping("/{id}")
    ApiResult<UserResponse> update(@PathVariable @NotNull Long id, @Valid @RequestBody UpdateUserRequest request);

    @DeleteMapping("/{id}")
    ApiResult<Void> delete(@PathVariable @NotNull Long id);

    @GetMapping("/{id}")
    ApiResult<UserResponse> getById(@PathVariable @NotNull Long id);

    @PostMapping("/{id}/roles")
    ApiResult<Void> assignRoles(@PathVariable @NotNull Long id, @Valid @RequestBody AssignRolesRequest request);
}
