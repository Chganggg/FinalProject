package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.rest.ReportApi;
import com.agrimanage.interfaces.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ReportController implements ReportApi {
    private final ReportService reportService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<Void> inventoryReport() {
        reportService.reportInventory();
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> salesReport() {
        reportService.reportSales();
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> financeReport() {
        reportService.reportFinance();
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> purchaseReport() {
        reportService.reportPurchase();
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> pesticideTraceReport() {
        reportService.reportPesticideTrace();
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> auditReport() {
        reportService.reportAudit();
        return ApiResult.ok(null);
    }
}
