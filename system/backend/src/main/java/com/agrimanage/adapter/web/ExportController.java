package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.rest.ExportApi;
import com.agrimanage.interfaces.service.ExportService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ExportController implements ExportApi {
    private final ExportService exportService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<Void> exportInventory(Object request) {
        exportService.exportInventory();
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> exportSales(Object request) {
        exportService.exportSales();
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> exportFinance(Object request) {
        exportService.exportFinance();
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> exportReceivables(Object request) {
        exportService.exportReceivables();
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> exportPesticideTrace(Object request) {
        exportService.exportPesticideTrace();
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> exportAudit(Object request) {
        exportService.exportAudit();
        return ApiResult.ok(null);
    }
}
