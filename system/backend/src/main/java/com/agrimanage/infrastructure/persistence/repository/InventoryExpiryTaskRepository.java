package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.InventoryExpiryTaskEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InventoryExpiryTaskRepository extends JpaRepository<InventoryExpiryTaskEntity, Long> {

    List<InventoryExpiryTaskEntity> findByBatchId(Long batchId);

    List<InventoryExpiryTaskEntity> findByStatus(String status);

    List<InventoryExpiryTaskEntity> findByWarningLevel(String warningLevel);
}
