package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.AccountsReceivableEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface AccountsReceivableRepository extends JpaRepository<AccountsReceivableEntity, Long> {

    List<AccountsReceivableEntity> findByCustomerId(Long customerId);

    List<AccountsReceivableEntity> findByOrderId(Long orderId);

    List<AccountsReceivableEntity> findByStatus(String status);

    List<AccountsReceivableEntity> findByDueDateBefore(LocalDate date);

    List<AccountsReceivableEntity> findByCustomerIdAndStatus(Long customerId, String status);
}
