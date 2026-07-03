package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.PriceCalculationRequest;
import com.agrimanage.interfaces.dto.PriceCalculationResponse;
import com.agrimanage.interfaces.dto.PriceConflictResponse;
import com.agrimanage.interfaces.dto.PriceSimulationRequest;
import com.agrimanage.interfaces.dto.PriceSimulationResponse;
import com.agrimanage.interfaces.rest.PricingApi;
import com.agrimanage.interfaces.service.PricingService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class PricingController implements PricingApi {
    private final PricingService pricingService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<PriceCalculationResponse> calculate(Object request) {
        return ApiResult.ok(pricingService.calculate((PriceCalculationRequest) request));
    }

    @Override
    public ApiResult<PriceSimulationResponse> simulate(Object request) {
        return ApiResult.ok(pricingService.simulate((PriceSimulationRequest) request));
    }

    @Override
    public ApiResult<List<PriceConflictResponse>> listConflicts() {
        return ApiResult.ok(pricingService.getConflicts());
    }
}
