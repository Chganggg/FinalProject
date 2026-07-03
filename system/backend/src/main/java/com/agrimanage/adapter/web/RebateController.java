package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.RebateCalculationRequest;
import com.agrimanage.interfaces.dto.RebateCalculationResponse;
import com.agrimanage.interfaces.dto.RebateResponse;
import com.agrimanage.interfaces.dto.RebateSettlementResponse;
import com.agrimanage.interfaces.rest.RebateApi;
import com.agrimanage.interfaces.service.RebateService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class RebateController implements RebateApi {
    private final RebateService rebateService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<RebateCalculationResponse> calculate(Object request) {
        return ApiResult.ok(rebateService.calculate((RebateCalculationRequest) request));
    }

    @Override
    public ApiResult<RebateSettlementResponse> settle(Object request) {
        return ApiResult.ok(rebateService.settle(null));
    }

    @Override
    public ApiResult<PageResponse<RebateResponse>> list(int page, int size) {
        return ApiResult.ok(rebateService.list(page, size));
    }
}
