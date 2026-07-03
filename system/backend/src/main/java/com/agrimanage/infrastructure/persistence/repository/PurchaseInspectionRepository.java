package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.PurchaseInspectionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseInspectionRepository extends JpaRepository<PurchaseInspectionEntity, Long> {

    Optional<PurchaseInspectionEntity> findByInspectionNo(String inspectionNo);

    List<PurchaseInspectionEntity> findByOrderId(Long orderId);

    List<PurchaseInspectionEntity> findByBatchId(Long batchId);
}
