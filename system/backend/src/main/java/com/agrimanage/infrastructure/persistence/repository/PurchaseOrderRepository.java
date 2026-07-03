package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.PurchaseOrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrderEntity, Long> {

    Optional<PurchaseOrderEntity> findByOrderNo(String orderNo);

    List<PurchaseOrderEntity> findByPlanId(Long planId);

    List<PurchaseOrderEntity> findBySupplierId(Long supplierId);

    List<PurchaseOrderEntity> findByStatus(String status);
}
