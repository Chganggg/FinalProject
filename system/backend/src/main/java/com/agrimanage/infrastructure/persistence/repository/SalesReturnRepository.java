package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.SalesReturnEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SalesReturnRepository extends JpaRepository<SalesReturnEntity, Long> {

    Optional<SalesReturnEntity> findByReturnNo(String returnNo);

    List<SalesReturnEntity> findByOrderId(Long orderId);

    List<SalesReturnEntity> findByCustomerId(Long customerId);

    List<SalesReturnEntity> findByStatus(String status);
}
