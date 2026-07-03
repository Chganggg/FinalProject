package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PurchaseBatchResponse;
import com.agrimanage.interfaces.dto.PurchaseOrderResponse;
import com.agrimanage.interfaces.dto.QuoteCompareResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RequestMapping("/api/purchase")
public interface PurchaseOrderApi {

    @PostMapping("/orders")
    ApiResult<PurchaseOrderResponse> createOrder(@Valid @RequestBody Object request);

    @GetMapping("/orders")
    ApiResult<PageResponse<PurchaseOrderResponse>> listOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @GetMapping("/orders/{id}")
    ApiResult<PurchaseOrderResponse> getOrder(@PathVariable @NotNull Long id);

    @PostMapping("/orders/{id}/submit")
    ApiResult<Void> submitOrder(@PathVariable @NotNull Long id);

    @PostMapping("/orders/{id}/cancel")
    ApiResult<Void> cancelOrder(@PathVariable @NotNull Long id);

    @PostMapping("/orders/{id}/batches")
    ApiResult<Void> addBatches(@PathVariable @NotNull Long id, @Valid @RequestBody Object request);

    @GetMapping("/orders/{id}/batches")
    ApiResult<List<PurchaseBatchResponse>> listBatches(@PathVariable @NotNull Long id);

    @PostMapping("/quotes/compare")
    ApiResult<QuoteCompareResponse> compareQuotes(@Valid @RequestBody Object request);
}
