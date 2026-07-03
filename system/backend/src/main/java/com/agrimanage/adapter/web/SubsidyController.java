package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.BatchSubsidyRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.SubsidyRequest;
import com.agrimanage.interfaces.dto.SubsidyResponse;
import com.agrimanage.interfaces.rest.SubsidyApi;
import com.agrimanage.interfaces.service.SubsidyService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class SubsidyController implements SubsidyApi {
    private final SubsidyService subsidyService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<SubsidyResponse> create(Object request) {
        return ApiResult.ok(subsidyService.create((SubsidyRequest) request));
    }

    @Override
    public ApiResult<PageResponse<SubsidyResponse>> list(int page, int size) {
        return ApiResult.ok(subsidyService.list(page, size));
    }

    @Override
    public ApiResult<Void> batchPay(Object request) {
        subsidyService.batchPay((BatchSubsidyRequest) request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> secondSign(Long id) {
        subsidyService.secondSign(id);
        return ApiResult.ok(null);
    }
}
