package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.AuditLogResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import java.time.LocalDateTime;
import java.util.List;

public interface AuditService {

    PageResponse<AuditLogResponse> list(int page, int size, String username, LocalDateTime start,
                                        LocalDateTime end, String businessType);

    AuditLogResponse getById(Long id);

    void exportAsync();

    List<AuditLogResponse> getByBusiness(String businessType, String businessId);
}
