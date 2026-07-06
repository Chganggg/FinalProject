package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.ComplianceCheckResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PesticideTraceRequest;
import com.agrimanage.interfaces.dto.PesticideTraceResponse;
import com.agrimanage.interfaces.rest.PesticideTraceApi;
import com.agrimanage.interfaces.service.PesticideTraceService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class PesticideTraceController implements PesticideTraceApi {
    private final PesticideTraceService pesticideTraceService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<PesticideTraceResponse> create(PesticideTraceRequest request) {
        return ApiResult.ok(pesticideTraceService.create(request));
    }

    @Override
    public ApiResult<PageResponse<PesticideTraceResponse>> list(int page, int size) {
        return ApiResult.ok(pesticideTraceService.list(page, size));
    }

    @Override
    public ApiResult<PesticideTraceResponse> getById(Long id) {
        return ApiResult.ok(pesticideTraceService.getById(id));
    }

    @Override
    public ApiResult<List<PesticideTraceResponse>> listByBatch(String batchNo) {
        return ApiResult.ok(pesticideTraceService.getByBatch(batchNo));
    }

    @Override
    public ApiResult<List<PesticideTraceResponse>> listByCustomer(Long customerId) {
        return ApiResult.ok(pesticideTraceService.getByCustomer(customerId));
    }

    @Override
    public ApiResult<List<PesticideTraceResponse>> search(String q) {
        return ApiResult.ok(pesticideTraceService.search(q));
    }

    @Override
    public ApiResult<Void> sign(Long id) {
        pesticideTraceService.sign(id);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> archive(Long id) {
        pesticideTraceService.archive(id);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<ComplianceCheckResponse> complianceCheck() {
        return ApiResult.ok(pesticideTraceService.checkCompliance());
    }

    @Override
    public ApiResult<Void> exportTraces() {
        pesticideTraceService.export();
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> auditReport() {
        pesticideTraceService.auditReport();
        return ApiResult.ok(null);
    }
}
