package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.PriceRuleConflictEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PriceRuleConflictRepository extends JpaRepository<PriceRuleConflictEntity, Long> {

    List<PriceRuleConflictEntity> findBySimulationId(Long simulationId);

    List<PriceRuleConflictEntity> findByStatus(String status);
}
