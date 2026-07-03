package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.BossDecisionRuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BossDecisionRuleRepository extends JpaRepository<BossDecisionRuleEntity, Long> {

    List<BossDecisionRuleEntity> findByRuleType(String ruleType);

    List<BossDecisionRuleEntity> findByIsActiveTrue();
}
