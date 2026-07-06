package com.agrimanage.application;

import com.agrimanage.infrastructure.persistence.entity.AuditLogEntity;
import com.agrimanage.infrastructure.persistence.repository.AuditLogRepository;
import com.agrimanage.interfaces.service.AuditService;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

class AuditQueryServiceTest extends BaseServiceTest {

    @Autowired
    private AuditService auditService;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Test
    void listAppliesUsernameBusinessTypeAndDateFilters() {
        String username = "audit-user-" + UUID.randomUUID();
        AuditLogEntity matching = saveLog(username, "APPROVAL", LocalDateTime.now().minusHours(1));
        saveLog("sales01", "APPROVAL", LocalDateTime.now().minusHours(1));
        saveLog(username, "SALE", LocalDateTime.now().minusHours(1));
        saveLog(username, "APPROVAL", LocalDateTime.now().minusDays(5));

        assertThat(auditService.list(0, 20, username,
                LocalDateTime.now().minusDays(1), LocalDateTime.now(), "APPROVAL").getContent())
                .extracting("id")
                .containsExactly(matching.getId());
    }

    private AuditLogEntity saveLog(String username, String businessType, LocalDateTime createdAt) {
        AuditLogEntity log = new AuditLogEntity();
        log.setUsername(username);
        log.setAction("TEST");
        log.setBusinessType(businessType);
        log.setBusinessId("1");
        log.setDetail("test");
        log.setCreatedAt(createdAt);
        return auditLogRepository.save(log);
    }
}
