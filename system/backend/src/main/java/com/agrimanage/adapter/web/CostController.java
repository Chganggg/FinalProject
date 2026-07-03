package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.CostAdjustmentRequest;
import com.agrimanage.interfaces.dto.CostAdjustmentResponse;
import com.agrimanage.interfaces.dto.CostDifferenceResponse;
import com.agrimanage.interfaces.rest.CostApi;
import com.agrimanage.interfaces.service.CostService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class CostController implements CostApi {
    private final CostService costService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<CostAdjustmentResponse> adjust(Object request) {
        return ApiResult.ok(costService.adjust((CostAdjustmentRequest) request));
    }

    @Override
    public ApiResult<List<CostDifferenceResponse>> listDifferences() {
        return ApiResult.ok(costService.getDifferences());
    }
}
