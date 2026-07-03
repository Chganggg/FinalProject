package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.PurchaseEmergencyEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseEmergencyEventRepository extends JpaRepository<PurchaseEmergencyEventEntity, Long> {

    List<PurchaseEmergencyEventEntity> findByOrderId(Long orderId);

    Optional<PurchaseEmergencyEventEntity> findByEventNo(String eventNo);
}
