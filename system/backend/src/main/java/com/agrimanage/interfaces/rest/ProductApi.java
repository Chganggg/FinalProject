package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.CreateProductRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PriceHistoryResponse;
import com.agrimanage.interfaces.dto.ProductResponse;
import com.agrimanage.interfaces.dto.SafetyStockRequest;
import com.agrimanage.interfaces.dto.TaxRuleRequest;
import com.agrimanage.interfaces.dto.ToxicityRuleRequest;
import com.agrimanage.interfaces.dto.UpdateProductRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RequestMapping("/api/products")
public interface ProductApi {

    @GetMapping
    ApiResult<PageResponse<ProductResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @PostMapping
    ApiResult<ProductResponse> create(@Valid @RequestBody CreateProductRequest request);

    @PutMapping("/{id}")
    ApiResult<ProductResponse> update(@PathVariable @NotNull Long id, @Valid @RequestBody UpdateProductRequest request);

    @GetMapping("/{id}")
    ApiResult<ProductResponse> getById(@PathVariable @NotNull Long id);

    @PostMapping("/{id}/tax-rule")
    ApiResult<Void> setTaxRule(@PathVariable @NotNull Long id, @Valid @RequestBody TaxRuleRequest request);

    @PostMapping("/{id}/safety-stock")
    ApiResult<Void> setSafetyStock(@PathVariable @NotNull Long id, @Valid @RequestBody SafetyStockRequest request);

    @PostMapping("/{id}/toxicity-rule")
    ApiResult<Void> setToxicityRule(@PathVariable @NotNull Long id, @Valid @RequestBody ToxicityRuleRequest request);

    @GetMapping("/{id}/price-history")
    ApiResult<List<PriceHistoryResponse>> getPriceHistory(@PathVariable @NotNull Long id);
}
