package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.PurchaseBatchEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseBatchRepository extends JpaRepository<PurchaseBatchEntity, Long> {

    List<PurchaseBatchEntity> findByOrderId(Long orderId);

    Optional<PurchaseBatchEntity> findByBatchNo(String batchNo);

    Optional<PurchaseBatchEntity> findByOrderItemId(Long orderItemId);
}
