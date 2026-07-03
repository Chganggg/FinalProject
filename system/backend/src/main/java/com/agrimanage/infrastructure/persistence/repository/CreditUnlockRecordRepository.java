package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.CreditUnlockRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CreditUnlockRecordRepository extends JpaRepository<CreditUnlockRecordEntity, Long> {

    List<CreditUnlockRecordEntity> findByCustomerId(Long customerId);
}
