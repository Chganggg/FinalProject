package com.agrimanage.adapter.web;

import com.agrimanage.application.service.ReportDownloadService;
import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.AuditLogResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.rest.AuditApi;
import com.agrimanage.interfaces.service.AuditService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AuditController implements AuditApi {
    private final AuditService auditService;
    private final ReportDownloadService reportDownloadService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<PageResponse<AuditLogResponse>> list(int page, int size, String username,
                                                          String startDate, String endDate,
                                                          String businessType) {
        return ApiResult.ok(auditService.list(page, size, blankToNull(username),
                parseStart(startDate), parseEnd(endDate), blankToNull(businessType)));
    }

    @Override
    public ApiResult<AuditLogResponse> getById(Long id) {
        return ApiResult.ok(auditService.getById(id));
    }

    @Override
    public ResponseEntity<byte[]> exportLogs(String username, String startDate, String endDate, String businessType) {
        auditService.exportAsync();
        return reportDownloadService.auditLogs(
                blankToNull(username),
                parseStart(startDate),
                parseEnd(endDate),
                blankToNull(businessType));
    }

    @Override
    public ApiResult<List<AuditLogResponse>> listByBusiness(String businessType, String businessId) {
        return ApiResult.ok(auditService.getByBusiness(businessType, businessId));
    }

    private LocalDateTime parseStart(String date) {
        return blankToNull(date) == null ? null : LocalDate.parse(date).atStartOfDay();
    }

    private LocalDateTime parseEnd(String date) {
        return blankToNull(date) == null ? null : LocalDate.parse(date).plusDays(1).atStartOfDay().minusNanos(1);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
