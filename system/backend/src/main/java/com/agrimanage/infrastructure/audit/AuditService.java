package com.agrimanage.infrastructure.audit;

import com.agrimanage.infrastructure.persistence.entity.AuditLogEntity;
import com.agrimanage.infrastructure.persistence.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    @Async
    public void log(String username, String action, String businessType, String businessId,
                    String detail, String ipAddress) {
        AuditLogEntity log = new AuditLogEntity();
        log.setUsername(username);
        log.setAction(action);
        log.setBusinessType(businessType);
        log.setBusinessId(String.valueOf(businessId));
        log.setDetail(detail);
        log.setIpAddress(ipAddress);
        log.setCreatedAt(LocalDateTime.now());
        auditLogRepository.save(log);
    }

    @Async
    public void logCreate(String username, String businessType, String businessId, String detail) {
        log(username, "CREATE", businessType, businessId, detail, null);
    }

    @Async
    public void logUpdate(String username, String businessType, String businessId, String detail) {
        log(username, "UPDATE", businessType, businessId, detail, null);
    }

    @Async
    public void logDelete(String username, String businessType, String businessId, String detail) {
        log(username, "DELETE", businessType, businessId, detail, null);
    }

    @Async
    public void logApprove(String username, String businessType, String businessId, String detail) {
        log(username, "APPROVE", businessType, businessId, detail, null);
    }
}
