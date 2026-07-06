package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.RebateCalculationRequest;
import com.agrimanage.interfaces.dto.RebateCalculationResponse;
import com.agrimanage.interfaces.dto.RebateResponse;
import com.agrimanage.interfaces.dto.RebateSettlementResponse;
import com.agrimanage.interfaces.rest.RebateApi;
import com.agrimanage.interfaces.service.RebateService;
import java.util.Map;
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
    public ApiResult<RebateCalculationResponse> calculate(RebateCalculationRequest request) {
        return ApiResult.ok(rebateService.calculate(request));
    }

    @Override
    public ApiResult<RebateSettlementResponse> settle(Map<String, Object> request) {
        Long ruleId = null;
        if (request != null) {
            Object value = request.getOrDefault("ruleId", request.get("rebateId"));
            if (value instanceof Number number) {
                ruleId = number.longValue();
            } else if (value != null && !value.toString().isBlank()) {
                ruleId = Long.parseLong(value.toString());
            }
        }
        return ApiResult.ok(rebateService.settle(ruleId));
    }

    @Override
    public ApiResult<PageResponse<RebateResponse>> list(int page, int size) {
        return ApiResult.ok(rebateService.list(page, size));
    }
}
