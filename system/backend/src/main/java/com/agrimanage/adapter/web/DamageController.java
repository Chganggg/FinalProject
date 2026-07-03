package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.DamageRequest;
import com.agrimanage.interfaces.dto.DamageResponse;
import com.agrimanage.interfaces.dto.DisposeRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.rest.DamageApi;
import com.agrimanage.interfaces.service.DamageService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class DamageController implements DamageApi {
    private final DamageService damageService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<DamageResponse> create(Object request) {
        return ApiResult.ok(damageService.create((DamageRequest) request));
    }

    @Override
    public ApiResult<PageResponse<DamageResponse>> list(int page, int size) {
        return ApiResult.ok(damageService.list(page, size));
    }

    @Override
    public ApiResult<DamageResponse> getById(Long id) {
        return ApiResult.ok(damageService.getById(id));
    }

    @Override
    public ApiResult<Void> dispose(Long id, Object request) {
        damageService.dispose(id, (DisposeRequest) request);
        return ApiResult.ok(null);
    }
}
