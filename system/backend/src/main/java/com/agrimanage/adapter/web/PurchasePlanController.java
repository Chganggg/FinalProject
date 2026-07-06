package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PurchasePlanRequest;
import com.agrimanage.interfaces.dto.PurchasePlanResponse;
import com.agrimanage.interfaces.rest.PurchasePlanApi;
import com.agrimanage.interfaces.service.PurchasePlanService;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class PurchasePlanController implements PurchasePlanApi {
    private final PurchasePlanService purchasePlanService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<PurchasePlanResponse> create(PurchasePlanRequest request) {
        return ApiResult.ok(purchasePlanService.create(request));
    }

    @Override
    public ApiResult<PageResponse<PurchasePlanResponse>> list(int page, int size) {
        return ApiResult.ok(purchasePlanService.list(page, size));
    }

    @Override
    public ApiResult<PurchasePlanResponse> getById(Long id) {
        return ApiResult.ok(purchasePlanService.getById(id));
    }

    @Override
    public ApiResult<Void> submit(Long id) {
        purchasePlanService.submit(id);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> approveRequest(Long id, Map<String, Object> request) {
        purchasePlanService.approveRequest(id);
        return ApiResult.ok(null);
    }
}
