package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.CostAdjustmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CostAdjustmentRepository extends JpaRepository<CostAdjustmentEntity, Long> {

    List<CostAdjustmentEntity> findByBatchId(Long batchId);

    Optional<CostAdjustmentEntity> findByAdjustmentNo(String adjustmentNo);
}
