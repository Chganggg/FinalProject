package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.InvoiceRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceRecordRepository extends JpaRepository<InvoiceRecordEntity, Long> {

    Optional<InvoiceRecordEntity> findByInvoiceNo(String invoiceNo);

    List<InvoiceRecordEntity> findByOrderId(Long orderId);

    List<InvoiceRecordEntity> findByLinkedPurchaseId(Long linkedPurchaseId);
}
