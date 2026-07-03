package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.WarehouseLocationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WarehouseLocationRepository extends JpaRepository<WarehouseLocationEntity, Long> {

    List<WarehouseLocationEntity> findByWarehouseId(Long warehouseId);

    List<WarehouseLocationEntity> findByWarehouseIdAndIsActiveTrue(Long warehouseId);

    Optional<WarehouseLocationEntity> findByLocationCode(String locationCode);

    List<WarehouseLocationEntity> findByWarehouseIdAndAllowedToxicityLevel(Long warehouseId, String allowedToxicityLevel);
}
