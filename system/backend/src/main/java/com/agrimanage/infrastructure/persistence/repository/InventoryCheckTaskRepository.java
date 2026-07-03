package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.InventoryCheckTaskEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryCheckTaskRepository extends JpaRepository<InventoryCheckTaskEntity, Long> {

    List<InventoryCheckTaskEntity> findByWarehouseId(Long warehouseId);

    List<InventoryCheckTaskEntity> findByStatus(String status);

    Optional<InventoryCheckTaskEntity> findByTaskNo(String taskNo);
}
