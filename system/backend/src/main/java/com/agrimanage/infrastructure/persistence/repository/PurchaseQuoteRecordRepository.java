package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.PurchaseQuoteRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PurchaseQuoteRecordRepository extends JpaRepository<PurchaseQuoteRecordEntity, Long> {

    List<PurchaseQuoteRecordEntity> findByOrderId(Long orderId);

    List<PurchaseQuoteRecordEntity> findByOrderIdAndSupplierId(Long orderId, Long supplierId);
}
