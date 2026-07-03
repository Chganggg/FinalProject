package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.OperationLockEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OperationLockRepository extends JpaRepository<OperationLockEntity, Long> {

    Optional<OperationLockEntity> findByBusinessTypeAndBusinessId(String businessType, String businessId);
}
