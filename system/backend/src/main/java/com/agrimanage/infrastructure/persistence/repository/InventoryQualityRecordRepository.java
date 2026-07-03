package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.InventoryQualityRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InventoryQualityRecordRepository extends JpaRepository<InventoryQualityRecordEntity, Long> {

    List<InventoryQualityRecordEntity> findByBatchId(Long batchId);
}
