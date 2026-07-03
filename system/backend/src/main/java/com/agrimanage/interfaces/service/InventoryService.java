package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.BatchResponse;
import com.agrimanage.interfaces.dto.CapitalOccupationResponse;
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

public interface InventoryService {

    InboundResponse createInbound(InboundRequest req);

    PageResponse<InboundResponse> listInbounds(int page, int size);

    InboundResponse getInbound(Long id);

    void qualityCheck(Long id, QualityCheckRequest req);

    void confirmInbound(Long id);

    OutboundRecommendResponse recommendOutbound(OutboundRecommendRequest req);

    OutboundResponse executeOutbound(OutboundExecuteRequest req);

    void fifoOverrideRequest(FifoOverrideRequest req);

    PageResponse<InventoryAvailableResponse> getAvailable(int page, int size, Long productId);

    PageResponse<BatchResponse> listBatches(int page, int size, Long productId);

    BatchResponse getBatch(Long id);

    void lockBatch(Long id, LockBatchRequest req);

    void unlockRequest(Long id, UnlockRequest req);

    PageResponse<MovementResponse> listMovements(int page, int size);

    InventorySummaryResponse getSummary();

    CapitalOccupationResponse getCapitalOccupation();

    void negativeStockCheck();
}
