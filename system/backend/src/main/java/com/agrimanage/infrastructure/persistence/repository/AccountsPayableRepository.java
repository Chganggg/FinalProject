package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.AccountsPayableEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AccountsPayableRepository extends JpaRepository<AccountsPayableEntity, Long> {

    List<AccountsPayableEntity> findBySupplierId(Long supplierId);

    List<AccountsPayableEntity> findByOrderId(Long orderId);

    List<AccountsPayableEntity> findByStatus(String status);
}
