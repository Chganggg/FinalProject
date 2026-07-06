package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.ApprovalActionRequest;
import com.agrimanage.interfaces.dto.ApprovalResponse;
import com.agrimanage.interfaces.dto.ApprovalStatisticsResponse;
import com.agrimanage.interfaces.dto.ApprovalTransferRequest;
import com.agrimanage.interfaces.dto.CreateApprovalRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import java.util.List;

public interface ApprovalService {

    ApprovalResponse createApproval(CreateApprovalRequest req);

    PageResponse<ApprovalResponse> listPending(int page, int size);

    PageResponse<ApprovalResponse> list(int page, int size, String status);

    ApprovalResponse getById(Long id);

    void approve(Long id, ApprovalActionRequest req);

    void reject(Long id, ApprovalActionRequest req);

    void transfer(Long id, ApprovalTransferRequest req);

    void cancel(Long id);

    List<ApprovalResponse> getByBusiness(String businessType, String businessId);

    ApprovalStatisticsResponse getStatistics();

    void applyApprovedAction(Long id);
}
