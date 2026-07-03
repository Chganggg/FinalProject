package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PurchasePlanRequest;
import com.agrimanage.interfaces.dto.PurchasePlanResponse;

public interface PurchasePlanService {

    PurchasePlanResponse create(PurchasePlanRequest req);

    PageResponse<PurchasePlanResponse> list(int page, int size);

    PurchasePlanResponse getById(Long id);

    void submit(Long id);

    void approveRequest(Long id);
}
