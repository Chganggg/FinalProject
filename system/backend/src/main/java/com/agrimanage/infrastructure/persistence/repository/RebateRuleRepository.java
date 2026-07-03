package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.RebateRuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RebateRuleRepository extends JpaRepository<RebateRuleEntity, Long> {

    List<RebateRuleEntity> findBySupplierId(Long supplierId);

    List<RebateRuleEntity> findBySupplierIdAndIsActiveTrue(Long supplierId);
}
