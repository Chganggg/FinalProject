package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.InventoryOutboundEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryOutboundRepository extends JpaRepository<InventoryOutboundEntity, Long> {

    Optional<InventoryOutboundEntity> findByOutboundNo(String outboundNo);

    List<InventoryOutboundEntity> findByOrderId(Long orderId);
}
