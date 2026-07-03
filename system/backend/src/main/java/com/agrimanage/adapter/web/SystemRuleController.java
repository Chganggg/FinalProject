package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.CreateSystemRuleRequest;
import com.agrimanage.interfaces.dto.SystemRuleResponse;
import com.agrimanage.interfaces.dto.UpdateSystemRuleRequest;
import com.agrimanage.interfaces.rest.SystemRuleApi;
import com.agrimanage.interfaces.service.SystemRuleService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class SystemRuleController implements SystemRuleApi {
    private final SystemRuleService systemRuleService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<List<SystemRuleResponse>> list() {
        return ApiResult.ok(systemRuleService.listAll());
    }

    @Override
    public ApiResult<SystemRuleResponse> update(Long id, Object request) {
        return ApiResult.ok(systemRuleService.update(id, (UpdateSystemRuleRequest) request));
    }

    @Override
    public ApiResult<SystemRuleResponse> create(Object request) {
        return ApiResult.ok(systemRuleService.create((CreateSystemRuleRequest) request));
    }
}
