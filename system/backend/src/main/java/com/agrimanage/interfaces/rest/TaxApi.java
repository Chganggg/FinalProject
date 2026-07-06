package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.TaxRuleResponse;
import com.agrimanage.interfaces.dto.TaxValidationRequest;
import com.agrimanage.interfaces.dto.TaxValidationResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/finance/tax")
public interface TaxApi {

    @PostMapping("/validate")
    ApiResult<TaxValidationResponse> validate(@Valid @RequestBody TaxValidationRequest request);

    @GetMapping("/product/{productId}")
    ApiResult<TaxRuleResponse> getByProduct(@PathVariable @NotNull Long productId);
}
