package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.AuditLogResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RequestMapping("/api/audit-logs")
public interface AuditApi {

    @GetMapping
    ApiResult<PageResponse<AuditLogResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @GetMapping("/{id}")
    ApiResult<AuditLogResponse> getById(@PathVariable @NotNull Long id);

    @GetMapping("/export")
    ApiResult<Void> exportLogs();

    @GetMapping("/business/{businessType}/{businessId}")
    ApiResult<List<AuditLogResponse>> listByBusiness(
            @PathVariable @NotNull String businessType,
            @PathVariable @NotNull String businessId);
}
