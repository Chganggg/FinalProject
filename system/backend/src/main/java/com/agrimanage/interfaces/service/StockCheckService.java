package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.ApprovalActionRequest;
import com.agrimanage.interfaces.dto.CheckResultRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.StockCheckRequest;
import com.agrimanage.interfaces.dto.StockCheckResponse;
import java.util.List;

public interface StockCheckService {

    StockCheckResponse createTask(StockCheckRequest req);

    PageResponse<StockCheckResponse> list(int page, int size);

    StockCheckResponse getById(Long id);

    void addResults(Long id, List<CheckResultRequest> req);

    void complete(Long id);

    void diffApproval(Long id, ApprovalActionRequest req);
}
