package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.ApprovalActionRequest;
import com.agrimanage.interfaces.dto.ApprovalResponse;
import com.agrimanage.interfaces.dto.ApprovalStatisticsResponse;
import com.agrimanage.interfaces.dto.ApprovalTransferRequest;
import com.agrimanage.interfaces.dto.CreateApprovalRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.rest.ApprovalApi;
import com.agrimanage.interfaces.service.ApprovalService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ApprovalController implements ApprovalApi {
    private final ApprovalService approvalService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<ApprovalResponse> create(Object request) {
        return ApiResult.ok(approvalService.createApproval((CreateApprovalRequest) request));
    }

    @Override
    public ApiResult<PageResponse<ApprovalResponse>> listPending(int page, int size) {
        return ApiResult.ok(approvalService.listPending(page, size));
    }

    @Override
    public ApiResult<ApprovalResponse> getById(Long id) {
        return ApiResult.ok(approvalService.getById(id));
    }

    @Override
    public ApiResult<Void> approve(Long id, Object request) {
        approvalService.approve(id, (ApprovalActionRequest) request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> reject(Long id, Object request) {
        approvalService.reject(id, (ApprovalActionRequest) request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> transfer(Long id, Object request) {
        approvalService.transfer(id, (ApprovalTransferRequest) request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> cancel(Long id) {
        approvalService.cancel(id);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<List<ApprovalResponse>> listByBusiness(String businessType, String businessId) {
        return ApiResult.ok(approvalService.getByBusiness(businessType, businessId));
    }

    @Override
    public ApiResult<ApprovalStatisticsResponse> statistics() {
        return ApiResult.ok(approvalService.getStatistics());
    }

    @Override
    public ApiResult<Void> applyApprovedAction(Long id) {
        approvalService.applyApprovedAction(id);
        return ApiResult.ok(null);
    }
}
