package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.RebateSettlementEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RebateSettlementRepository extends JpaRepository<RebateSettlementEntity, Long> {

    List<RebateSettlementEntity> findBySupplierId(Long supplierId);

    Optional<RebateSettlementEntity> findBySettlementNo(String settlementNo);
}
