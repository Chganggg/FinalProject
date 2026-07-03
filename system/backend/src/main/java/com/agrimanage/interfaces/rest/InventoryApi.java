package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.BatchResponse;
import com.agrimanage.interfaces.dto.CapitalOccupationResponse;
import com.agrimanage.interfaces.dto.ExpiryWarningResponse;
import com.agrimanage.interfaces.dto.InboundResponse;
import com.agrimanage.interfaces.dto.InventoryAvailableResponse;
import com.agrimanage.interfaces.dto.InventorySummaryResponse;
import com.agrimanage.interfaces.dto.MovementResponse;
import com.agrimanage.interfaces.dto.OutboundRecommendResponse;
import com.agrimanage.interfaces.dto.OutboundResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RequestMapping("/api/inventory")
public interface InventoryApi {

    @PostMapping("/inbounds")
    ApiResult<InboundResponse> createInbound(@Valid @RequestBody Object request);

    @GetMapping("/inbounds")
    ApiResult<PageResponse<InboundResponse>> listInbounds(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @GetMapping("/inbounds/{id}")
    ApiResult<InboundResponse> getInbound(@PathVariable @NotNull Long id);

    @PostMapping("/inbounds/{id}/quality-check")
    ApiResult<Void> qualityCheckInbound(@PathVariable @NotNull Long id, @Valid @RequestBody Object request);

    @PostMapping("/inbounds/{id}/confirm")
    ApiResult<Void> confirmInbound(@PathVariable @NotNull Long id);

    @PostMapping("/outbound/recommend")
    ApiResult<OutboundRecommendResponse> recommendOutbound(@Valid @RequestBody Object request);

    @PostMapping("/outbound/execute")
    ApiResult<OutboundResponse> executeOutbound(@Valid @RequestBody Object request);

    @PostMapping("/outbound/fifo-override-request")
    ApiResult<Void> fifoOverrideRequest(@Valid @RequestBody Object request);

    @GetMapping("/available")
    ApiResult<PageResponse<InventoryAvailableResponse>> listAvailable(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @GetMapping("/batches")
    ApiResult<PageResponse<BatchResponse>> listBatches(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @GetMapping("/batches/{id}")
    ApiResult<BatchResponse> getBatch(@PathVariable @NotNull Long id);

    @PostMapping("/batches/{id}/lock")
    ApiResult<Void> lockBatch(@PathVariable @NotNull Long id);

    @PostMapping("/batches/{id}/unlock-request")
    ApiResult<Void> unlockRequest(@PathVariable @NotNull Long id, @Valid @RequestBody Object request);

    @PostMapping("/expiry/scan")
    ApiResult<Void> scanExpiry();

    @GetMapping("/expiry/warnings")
    ApiResult<List<ExpiryWarningResponse>> expiryWarnings();

    @PostMapping("/expiry/{batchId}/action")
    ApiResult<Void> expiryAction(@PathVariable @NotNull Long batchId, @Valid @RequestBody Object request);

    @GetMapping("/movements")
    ApiResult<PageResponse<MovementResponse>> listMovements(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @GetMapping("/summary")
    ApiResult<InventorySummaryResponse> summary();

    @GetMapping("/capital-occupation")
    ApiResult<CapitalOccupationResponse> capitalOccupation();

    @PostMapping("/negative-stock-check")
    ApiResult<Void> negativeStockCheck();
}
