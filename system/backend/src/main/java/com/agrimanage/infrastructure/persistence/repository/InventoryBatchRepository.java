package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.InventoryBatchEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryBatchRepository extends JpaRepository<InventoryBatchEntity, Long>, JpaSpecificationExecutor<InventoryBatchEntity> {

    List<InventoryBatchEntity> findByProductId(Long productId);

    List<InventoryBatchEntity> findByProductIdAndStatus(Long productId, String status);

    Optional<InventoryBatchEntity> findByBatchNo(String batchNo);

    List<InventoryBatchEntity> findByProductIdAndStatusAndExpiryDateBefore(Long productId, String status, LocalDate date);

    List<InventoryBatchEntity> findByProductIdAndStatusOrderByProductionDateAscCreatedAtAscBatchNoAsc(Long productId, String status);

    List<InventoryBatchEntity> findByWarehouseId(Long warehouseId);
}
