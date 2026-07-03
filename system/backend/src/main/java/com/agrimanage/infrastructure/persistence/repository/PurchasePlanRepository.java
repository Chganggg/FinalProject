package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.PurchasePlanEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PurchasePlanRepository extends JpaRepository<PurchasePlanEntity, Long> {

    Optional<PurchasePlanEntity> findByPlanNo(String planNo);

    List<PurchasePlanEntity> findByStatus(String status);

    List<PurchasePlanEntity> findByPlanYear(Integer planYear);
}
