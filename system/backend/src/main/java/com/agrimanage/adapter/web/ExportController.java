package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.rest.ExportApi;
import com.agrimanage.interfaces.service.ExportService;
import java.util.Map;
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
    public ApiResult<Void> exportInventory(Map<String, Object> request) {
        exportService.exportInventory();
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> exportSales(Map<String, Object> request) {
        exportService.exportSales();
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> exportFinance(Map<String, Object> request) {
        exportService.exportFinance();
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> exportReceivables(Map<String, Object> request) {
        exportService.exportReceivables();
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> exportPesticideTrace(Map<String, Object> request) {
        exportService.exportPesticideTrace();
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> exportAudit(Map<String, Object> request) {
        exportService.exportAudit();
        return ApiResult.ok(null);
    }
}
