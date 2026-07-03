package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.AuditLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLogEntity, Long>, JpaSpecificationExecutor<AuditLogEntity> {

    List<AuditLogEntity> findByUsername(String username);

    List<AuditLogEntity> findByBusinessTypeAndBusinessId(String businessType, String businessId);

    List<AuditLogEntity> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);
}
