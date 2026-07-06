package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/export")
public interface ExportApi {

    @PostMapping("/inventory")
    ApiResult<Void> exportInventory(@Valid @RequestBody(required = false) Map<String, Object> request);

    @PostMapping("/sales")
    ApiResult<Void> exportSales(@Valid @RequestBody(required = false) Map<String, Object> request);

    @PostMapping("/finance")
    ApiResult<Void> exportFinance(@Valid @RequestBody(required = false) Map<String, Object> request);

    @PostMapping("/receivables")
    ApiResult<Void> exportReceivables(@Valid @RequestBody(required = false) Map<String, Object> request);

    @PostMapping("/pesticide-trace")
    ApiResult<Void> exportPesticideTrace(@Valid @RequestBody(required = false) Map<String, Object> request);

    @PostMapping("/audit")
    ApiResult<Void> exportAudit(@Valid @RequestBody(required = false) Map<String, Object> request);
}
