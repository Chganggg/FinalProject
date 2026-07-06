package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.BatchRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PurchaseBatchResponse;
import com.agrimanage.interfaces.dto.PurchaseOrderRequest;
import com.agrimanage.interfaces.dto.PurchaseOrderResponse;
import com.agrimanage.interfaces.dto.QuoteCompareResponse;
import com.agrimanage.interfaces.dto.QuoteRecordResponse;
import com.agrimanage.interfaces.rest.PurchaseOrderApi;
import com.agrimanage.interfaces.service.PurchaseOrderService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class PurchaseOrderController implements PurchaseOrderApi {
    private final PurchaseOrderService purchaseOrderService;

    @Override
    public ApiResult<PurchaseOrderResponse> createOrder(PurchaseOrderRequest request) {
        return ApiResult.ok(purchaseOrderService.create(request));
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
    public ApiResult<Void> addBatches(Long id, List<BatchRequest> request) {
        purchaseOrderService.addBatches(id, request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<List<PurchaseBatchResponse>> listBatches(Long id) {
        return ApiResult.ok(purchaseOrderService.getBatches(id));
    }

    @Override
    public ApiResult<QuoteCompareResponse> compareQuotes(Map<String, Object> request) {
        return compareQuote(null, null);
    }

    @Override
    public ApiResult<QuoteCompareResponse> compareQuote(Long productId, BigDecimal unitPrice) {
        QuoteCompareResponse response = new QuoteCompareResponse();
        response.setQuotes(new ArrayList<QuoteRecordResponse>());
        response.setRequiresApproval(false);
        response.setRecommendation("Current unit price is recorded. The order will be checked against recent historical prices.");
        return ApiResult.ok(response);
    }
}
