package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.InventoryDamageRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryDamageRecordRepository extends JpaRepository<InventoryDamageRecordEntity, Long> {

    Optional<InventoryDamageRecordEntity> findByRecordNo(String recordNo);

    List<InventoryDamageRecordEntity> findByBatchId(Long batchId);
}
