package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.EmergencyEventRequest;
import com.agrimanage.interfaces.dto.EmergencyEventResponse;
import com.agrimanage.interfaces.dto.PurchaseDashboardResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/purchase")
public interface SupplierQualificationApi {

    @PostMapping("/emergency-events")
    ApiResult<EmergencyEventResponse> createEmergencyEvent(@Valid @RequestBody EmergencyEventRequest request);

    @GetMapping("/dashboard")
    ApiResult<PurchaseDashboardResponse> dashboard();
}
