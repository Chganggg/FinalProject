package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.InventoryInboundEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryInboundRepository extends JpaRepository<InventoryInboundEntity, Long> {

    Optional<InventoryInboundEntity> findByInboundNo(String inboundNo);

    List<InventoryInboundEntity> findByStatus(String status);

    List<InventoryInboundEntity> findBySupplierId(Long supplierId);
}
