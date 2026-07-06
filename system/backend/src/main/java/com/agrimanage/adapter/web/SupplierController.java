package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.CreateSupplierRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.QualificationRequest;
import com.agrimanage.interfaces.dto.QualificationResponse;
import com.agrimanage.interfaces.dto.SupplierPriceResponse;
import com.agrimanage.interfaces.dto.SupplierResponse;
import com.agrimanage.interfaces.dto.SupplierScoreRequest;
import com.agrimanage.interfaces.dto.UpdateSupplierRequest;
import com.agrimanage.interfaces.rest.SupplierApi;
import com.agrimanage.interfaces.service.SupplierService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class SupplierController implements SupplierApi {
    private final SupplierService supplierService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<PageResponse<SupplierResponse>> list(int page, int size) {
        return ApiResult.ok(supplierService.list(page, size));
    }

    @Override
    public ApiResult<SupplierResponse> create(CreateSupplierRequest request) {
        return ApiResult.ok(supplierService.create(request));
    }

    @Override
    public ApiResult<SupplierResponse> update(Long id, UpdateSupplierRequest request) {
        return ApiResult.ok(supplierService.update(id, request));
    }

    @Override
    public ApiResult<SupplierResponse> getById(Long id) {
        return ApiResult.ok(supplierService.getById(id));
    }

    @Override
    public ApiResult<List<QualificationResponse>> getQualifications(Long id) {
        return ApiResult.ok(supplierService.getQualifications(id));
    }

    @Override
    public ApiResult<Void> addQualification(Long id, QualificationRequest request) {
        supplierService.addQualification(id, request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> score(Long id, SupplierScoreRequest request) {
        supplierService.addScore(id, request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<List<SupplierPriceResponse>> getPriceHistory(Long id) {
        return ApiResult.ok(supplierService.getPriceHistory(id));
    }
}
