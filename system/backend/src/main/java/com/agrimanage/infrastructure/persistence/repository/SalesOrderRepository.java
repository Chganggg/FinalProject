package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.SalesOrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SalesOrderRepository extends JpaRepository<SalesOrderEntity, Long>, JpaSpecificationExecutor<SalesOrderEntity> {

    Optional<SalesOrderEntity> findByOrderNo(String orderNo);

    List<SalesOrderEntity> findByCustomerId(Long customerId);

    List<SalesOrderEntity> findByStatus(String status);

    List<SalesOrderEntity> findBySalesPerson(String salesPerson);

    List<SalesOrderEntity> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);
}
