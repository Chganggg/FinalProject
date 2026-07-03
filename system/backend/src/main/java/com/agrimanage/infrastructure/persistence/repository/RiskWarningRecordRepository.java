package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.RiskWarningRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RiskWarningRecordRepository extends JpaRepository<RiskWarningRecordEntity, Long> {

    List<RiskWarningRecordEntity> findByIsResolvedFalse();

    List<RiskWarningRecordEntity> findByWarningType(String warningType);
}
