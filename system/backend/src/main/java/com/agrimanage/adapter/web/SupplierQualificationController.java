package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.EmergencyEventRequest;
import com.agrimanage.interfaces.dto.EmergencyEventResponse;
import com.agrimanage.interfaces.dto.PurchaseDashboardResponse;
import com.agrimanage.interfaces.rest.SupplierQualificationApi;
import com.agrimanage.interfaces.service.SupplierQualificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class SupplierQualificationController implements SupplierQualificationApi {
    private final SupplierQualificationService supplierQualificationService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<EmergencyEventResponse> createEmergencyEvent(Object request) {
        return ApiResult.ok(supplierQualificationService.createEmergency((EmergencyEventRequest) request));
    }

    @Override
    public ApiResult<PurchaseDashboardResponse> dashboard() {
        return ApiResult.ok(supplierQualificationService.getDashboard());
    }
}
