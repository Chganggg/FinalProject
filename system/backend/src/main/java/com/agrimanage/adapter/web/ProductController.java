package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.CreateProductRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PriceHistoryResponse;
import com.agrimanage.interfaces.dto.ProductResponse;
import com.agrimanage.interfaces.dto.SafetyStockRequest;
import com.agrimanage.interfaces.dto.TaxRuleRequest;
import com.agrimanage.interfaces.dto.ToxicityRuleRequest;
import com.agrimanage.interfaces.dto.UpdateProductRequest;
import com.agrimanage.interfaces.rest.ProductApi;
import com.agrimanage.interfaces.service.ProductService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ProductController implements ProductApi {
    private final ProductService productService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<PageResponse<ProductResponse>> list(int page, int size) {
        return ApiResult.ok(productService.list(page, size, null));
    }

    @Override
    public ApiResult<ProductResponse> create(CreateProductRequest request) {
        return ApiResult.ok(productService.create(request));
    }

    @Override
    public ApiResult<ProductResponse> update(Long id, UpdateProductRequest request) {
        return ApiResult.ok(productService.update(id, request));
    }

    @Override
    public ApiResult<ProductResponse> getById(Long id) {
        return ApiResult.ok(productService.getById(id));
    }

    @Override
    public ApiResult<Void> setTaxRule(Long id, TaxRuleRequest request) {
        productService.setTaxRule(id, request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> setSafetyStock(Long id, SafetyStockRequest request) {
        productService.setSafetyStock(id, request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> setToxicityRule(Long id, ToxicityRuleRequest request) {
        productService.setToxicityRule(id, request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<List<PriceHistoryResponse>> getPriceHistory(Long id) {
        return ApiResult.ok(productService.getPriceHistory(id));
    }
}
