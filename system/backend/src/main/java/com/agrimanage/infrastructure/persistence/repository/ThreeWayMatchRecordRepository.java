package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.ThreeWayMatchRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ThreeWayMatchRecordRepository extends JpaRepository<ThreeWayMatchRecordEntity, Long> {

    Optional<ThreeWayMatchRecordEntity> findByPurchaseOrderId(Long purchaseOrderId);

    Optional<ThreeWayMatchRecordEntity> findByInboundId(Long inboundId);

    Optional<ThreeWayMatchRecordEntity> findByInvoiceId(Long invoiceId);
}
