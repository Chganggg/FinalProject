package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.BatchRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PurchaseBatchResponse;
import com.agrimanage.interfaces.dto.PurchaseOrderRequest;
import com.agrimanage.interfaces.dto.PurchaseOrderResponse;
import com.agrimanage.interfaces.dto.QuoteCompareResponse;
import java.util.List;

public interface PurchaseOrderService {

    PurchaseOrderResponse create(PurchaseOrderRequest req);

    PageResponse<PurchaseOrderResponse> list(int page, int size);

    PurchaseOrderResponse getById(Long id);

    void submit(Long id);

    void cancel(Long id);

    void addBatches(Long id, List<BatchRequest> req);

    List<PurchaseBatchResponse> getBatches(Long id);

    QuoteCompareResponse compareQuotes(Long id);
}
