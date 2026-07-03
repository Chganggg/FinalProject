package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.PurchasePlanItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PurchasePlanItemRepository extends JpaRepository<PurchasePlanItemEntity, Long> {

    List<PurchasePlanItemEntity> findByPlanId(Long planId);
}
