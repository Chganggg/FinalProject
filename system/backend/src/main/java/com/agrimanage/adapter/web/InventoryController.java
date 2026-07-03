package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.BatchResponse;
import com.agrimanage.interfaces.dto.CapitalOccupationResponse;
import com.agrimanage.interfaces.dto.ExpiryActionRequest;
import com.agrimanage.interfaces.dto.ExpiryWarningResponse;
import com.agrimanage.interfaces.dto.FifoOverrideRequest;
import com.agrimanage.interfaces.dto.InboundRequest;
import com.agrimanage.interfaces.dto.InboundResponse;
import com.agrimanage.interfaces.dto.InventoryAvailableResponse;
import com.agrimanage.interfaces.dto.InventorySummaryResponse;
import com.agrimanage.interfaces.dto.LockBatchRequest;
import com.agrimanage.interfaces.dto.MovementResponse;
import com.agrimanage.interfaces.dto.OutboundExecuteRequest;
import com.agrimanage.interfaces.dto.OutboundRecommendRequest;
import com.agrimanage.interfaces.dto.OutboundRecommendResponse;
import com.agrimanage.interfaces.dto.OutboundResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.QualityCheckRequest;
import com.agrimanage.interfaces.dto.UnlockRequest;
import com.agrimanage.interfaces.rest.InventoryApi;
import com.agrimanage.interfaces.service.ExpiryService;
import com.agrimanage.interfaces.service.InventoryService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class InventoryController implements InventoryApi {
    private final InventoryService inventoryService;
    private final ExpiryService expiryService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<InboundResponse> createInbound(Object request) {
        return ApiResult.ok(inventoryService.createInbound((InboundRequest) request));
    }

    @Override
    public ApiResult<PageResponse<InboundResponse>> listInbounds(int page, int size) {
        return ApiResult.ok(inventoryService.listInbounds(page, size));
    }

    @Override
    public ApiResult<InboundResponse> getInbound(Long id) {
        return ApiResult.ok(inventoryService.getInbound(id));
    }

    @Override
    public ApiResult<Void> qualityCheckInbound(Long id, Object request) {
        inventoryService.qualityCheck(id, (QualityCheckRequest) request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> confirmInbound(Long id) {
        inventoryService.confirmInbound(id);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<OutboundRecommendResponse> recommendOutbound(Object request) {
        return ApiResult.ok(inventoryService.recommendOutbound((OutboundRecommendRequest) request));
    }

    @Override
    public ApiResult<OutboundResponse> executeOutbound(Object request) {
        return ApiResult.ok(inventoryService.executeOutbound((OutboundExecuteRequest) request));
    }

    @Override
    public ApiResult<Void> fifoOverrideRequest(Object request) {
        inventoryService.fifoOverrideRequest((FifoOverrideRequest) request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<PageResponse<InventoryAvailableResponse>> listAvailable(int page, int size) {
        return ApiResult.ok(inventoryService.getAvailable(page, size, null));
    }

    @Override
    public ApiResult<PageResponse<BatchResponse>> listBatches(int page, int size) {
        return ApiResult.ok(inventoryService.listBatches(page, size, null));
    }

    @Override
    public ApiResult<BatchResponse> getBatch(Long id) {
        return ApiResult.ok(inventoryService.getBatch(id));
    }

    @Override
    public ApiResult<Void> lockBatch(Long id) {
        inventoryService.lockBatch(id, (LockBatchRequest) null);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> unlockRequest(Long id, Object request) {
        inventoryService.unlockRequest(id, (UnlockRequest) request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> scanExpiry() {
        expiryService.scan();
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<List<ExpiryWarningResponse>> expiryWarnings() {
        return ApiResult.ok(expiryService.getWarnings());
    }

    @Override
    public ApiResult<Void> expiryAction(Long batchId, Object request) {
        expiryService.takeAction(batchId, (ExpiryActionRequest) request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<PageResponse<MovementResponse>> listMovements(int page, int size) {
        return ApiResult.ok(inventoryService.listMovements(page, size));
    }

    @Override
    public ApiResult<InventorySummaryResponse> summary() {
        return ApiResult.ok(inventoryService.getSummary());
    }

    @Override
    public ApiResult<CapitalOccupationResponse> capitalOccupation() {
        return ApiResult.ok(inventoryService.getCapitalOccupation());
    }

    @Override
    public ApiResult<Void> negativeStockCheck() {
        inventoryService.negativeStockCheck();
        return ApiResult.ok(null);
    }
}
