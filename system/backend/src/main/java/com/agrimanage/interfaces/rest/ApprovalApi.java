package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.ApprovalActionRequest;
import com.agrimanage.interfaces.dto.ApprovalResponse;
import com.agrimanage.interfaces.dto.ApprovalStatisticsResponse;
import com.agrimanage.interfaces.dto.ApprovalTransferRequest;
import com.agrimanage.interfaces.dto.CreateApprovalRequest;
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

@RequestMapping("/api/approvals")
public interface ApprovalApi {

    @PostMapping
    ApiResult<ApprovalResponse> create(@Valid @RequestBody CreateApprovalRequest request);

    @GetMapping
    ApiResult<PageResponse<ApprovalResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status);

    @GetMapping("/pending")
    ApiResult<PageResponse<ApprovalResponse>> listPending(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @GetMapping("/{id}")
    ApiResult<ApprovalResponse> getById(@PathVariable @NotNull Long id);

    @PostMapping("/{id}/approve")
    ApiResult<Void> approve(@PathVariable @NotNull Long id, @Valid @RequestBody(required = false) ApprovalActionRequest request);

    @PostMapping("/{id}/reject")
    ApiResult<Void> reject(@PathVariable @NotNull Long id, @Valid @RequestBody(required = false) ApprovalActionRequest request);

    @PostMapping("/{id}/transfer")
    ApiResult<Void> transfer(@PathVariable @NotNull Long id, @Valid @RequestBody ApprovalTransferRequest request);

    @PostMapping("/{id}/cancel")
    ApiResult<Void> cancel(@PathVariable @NotNull Long id);

    @GetMapping("/business/{businessType}/{businessId}")
    ApiResult<List<ApprovalResponse>> listByBusiness(
            @PathVariable @NotNull String businessType,
            @PathVariable @NotNull String businessId);

    @GetMapping("/statistics")
    ApiResult<ApprovalStatisticsResponse> statistics();

    @PostMapping("/{id}/apply-approved-action")
    ApiResult<Void> applyApprovedAction(@PathVariable @NotNull Long id);
}
