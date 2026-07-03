package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.BatchSubsidyRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.SubsidyRequest;
import com.agrimanage.interfaces.dto.SubsidyResponse;

public interface SubsidyService {

    SubsidyResponse create(SubsidyRequest req);

    PageResponse<SubsidyResponse> list(int page, int size);

    void batchPay(BatchSubsidyRequest req);

    void secondSign(Long id);
}
