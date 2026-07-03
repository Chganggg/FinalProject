package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.SubsidyRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubsidyRecordRepository extends JpaRepository<SubsidyRecordEntity, Long> {

    Optional<SubsidyRecordEntity> findByRecordNo(String recordNo);

    List<SubsidyRecordEntity> findByCustomerId(Long customerId);

    List<SubsidyRecordEntity> findByBatchNo(String batchNo);

    List<SubsidyRecordEntity> findByStatus(String status);
}
