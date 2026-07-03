package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.SalesCreditApplicationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SalesCreditApplicationRepository extends JpaRepository<SalesCreditApplicationEntity, Long> {

    Optional<SalesCreditApplicationEntity> findByOrderId(Long orderId);

    List<SalesCreditApplicationEntity> findByCustomerId(Long customerId);

    List<SalesCreditApplicationEntity> findByStatus(String status);
}
