package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.InventoryMovementEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface InventoryMovementRepository extends JpaRepository<InventoryMovementEntity, Long> {

    List<InventoryMovementEntity> findByBatchId(Long batchId);

    List<InventoryMovementEntity> findByProductId(Long productId);

    List<InventoryMovementEntity> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);
}
