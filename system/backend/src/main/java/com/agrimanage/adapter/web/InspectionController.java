package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.InspectionDecisionRequest;
import com.agrimanage.interfaces.dto.InspectionRequest;
import com.agrimanage.interfaces.dto.InspectionResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.rest.InspectionApi;
import com.agrimanage.interfaces.service.InspectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class InspectionController implements InspectionApi {
    private final InspectionService inspectionService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<InspectionResponse> create(InspectionRequest request) {
        return ApiResult.ok(inspectionService.create(request));
    }

    @Override
    public ApiResult<PageResponse<InspectionResponse>> list(int page, int size) {
        return ApiResult.ok(inspectionService.list(page, size));
    }

    @Override
    public ApiResult<Void> pass(Long id) {
        inspectionService.pass(id);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> reject(Long id, InspectionDecisionRequest request) {
        inspectionService.reject(id, request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> concessionAccept(Long id, InspectionDecisionRequest request) {
        inspectionService.concessionAccept(id);
        return ApiResult.ok(null);
    }
}
