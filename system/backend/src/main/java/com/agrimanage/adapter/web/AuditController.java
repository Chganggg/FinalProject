package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.AuditLogResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.rest.AuditApi;
import com.agrimanage.interfaces.service.AuditService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AuditController implements AuditApi {
    private final AuditService auditService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<PageResponse<AuditLogResponse>> list(int page, int size) {
        return ApiResult.ok(auditService.list(page, size, null, null, null));
    }

    @Override
    public ApiResult<AuditLogResponse> getById(Long id) {
        return ApiResult.ok(auditService.getById(id));
    }

    @Override
    public ApiResult<Void> exportLogs() {
        auditService.exportAsync();
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<List<AuditLogResponse>> listByBusiness(String businessType, String businessId) {
        return ApiResult.ok(auditService.getByBusiness(businessType, businessId));
    }
}
