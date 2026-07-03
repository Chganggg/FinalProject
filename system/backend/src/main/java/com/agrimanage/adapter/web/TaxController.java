package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.TaxRuleResponse;
import com.agrimanage.interfaces.dto.TaxValidationRequest;
import com.agrimanage.interfaces.dto.TaxValidationResponse;
import com.agrimanage.interfaces.rest.TaxApi;
import com.agrimanage.interfaces.service.TaxService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class TaxController implements TaxApi {
    private final TaxService taxService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<TaxValidationResponse> validate(Object request) {
        return ApiResult.ok(taxService.validate((TaxValidationRequest) request));
    }

    @Override
    public ApiResult<TaxRuleResponse> getByProduct(Long productId) {
        return ApiResult.ok(taxService.getByProduct(productId));
    }
}
