package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.CustomerPurchaseHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CustomerPurchaseHistoryRepository extends JpaRepository<CustomerPurchaseHistoryEntity, Long> {

    List<CustomerPurchaseHistoryEntity> findByCustomerIdOrderByPurchaseDateDesc(Long customerId);

    List<CustomerPurchaseHistoryEntity> findTop3ByCustomerIdOrderByPurchaseDateDesc(Long customerId);
}
