package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.InventoryLockEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InventoryLockRepository extends JpaRepository<InventoryLockEntity, Long> {

    List<InventoryLockEntity> findByBatchId(Long batchId);

    List<InventoryLockEntity> findByLockType(String lockType);
}
