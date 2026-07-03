package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/reports")
public interface ReportApi {

    @GetMapping("/inventory")
    ApiResult<Void> inventoryReport();

    @GetMapping("/sales")
    ApiResult<Void> salesReport();

    @GetMapping("/finance")
    ApiResult<Void> financeReport();

    @GetMapping("/purchase")
    ApiResult<Void> purchaseReport();

    @GetMapping("/pesticide-trace")
    ApiResult<Void> pesticideTraceReport();

    @GetMapping("/audit")
    ApiResult<Void> auditReport();
}
