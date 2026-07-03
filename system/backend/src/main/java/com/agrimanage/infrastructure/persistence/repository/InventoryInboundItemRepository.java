package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.InventoryInboundItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InventoryInboundItemRepository extends JpaRepository<InventoryInboundItemEntity, Long> {

    List<InventoryInboundItemEntity> findByInboundId(Long inboundId);
}
