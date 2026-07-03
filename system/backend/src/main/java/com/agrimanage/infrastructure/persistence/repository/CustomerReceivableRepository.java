package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.CustomerReceivableEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface CustomerReceivableRepository extends JpaRepository<CustomerReceivableEntity, Long> {

    List<CustomerReceivableEntity> findByCustomerId(Long customerId);

    List<CustomerReceivableEntity> findByOrderId(Long orderId);

    List<CustomerReceivableEntity> findByStatus(String status);

    List<CustomerReceivableEntity> findByDueDateBefore(LocalDate date);
}
