package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.BatchRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PurchaseBatchResponse;
import com.agrimanage.interfaces.dto.PurchaseOrderRequest;
import com.agrimanage.interfaces.dto.PurchaseOrderResponse;
import com.agrimanage.interfaces.dto.QuoteCompareResponse;
import com.agrimanage.interfaces.rest.PurchaseOrderApi;
import com.agrimanage.interfaces.service.PurchaseOrderService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class PurchaseOrderController implements PurchaseOrderApi {
    private final PurchaseOrderService purchaseOrderService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<PurchaseOrderResponse> createOrder(Object request) {
        return ApiResult.ok(purchaseOrderService.create((PurchaseOrderRequest) request));
    }

    @Override
    public ApiResult<PageResponse<PurchaseOrderResponse>> listOrders(int page, int size) {
        return ApiResult.ok(purchaseOrderService.list(page, size));
    }

    @Override
    public ApiResult<PurchaseOrderResponse> getOrder(Long id) {
        return ApiResult.ok(purchaseOrderService.getById(id));
    }

    @Override
    public ApiResult<Void> submitOrder(Long id) {
        purchaseOrderService.submit(id);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> cancelOrder(Long id) {
        purchaseOrderService.cancel(id);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> addBatches(Long id, Object request) {
        purchaseOrderService.addBatches(id, (List<BatchRequest>) request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<List<PurchaseBatchResponse>> listBatches(Long id) {
        return ApiResult.ok(purchaseOrderService.getBatches(id));
    }

    @Override
    public ApiResult<QuoteCompareResponse> compareQuotes(Object request) {
        return ApiResult.ok(purchaseOrderService.compareQuotes(null));
    }
}
