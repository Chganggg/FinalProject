package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.PesticideTraceRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface PesticideTraceRecordRepository extends JpaRepository<PesticideTraceRecordEntity, Long>, JpaSpecificationExecutor<PesticideTraceRecordEntity> {

    List<PesticideTraceRecordEntity> findByBatchNo(String batchNo);

    List<PesticideTraceRecordEntity> findByCustomerId(Long customerId);

    List<PesticideTraceRecordEntity> findBySaleDateBetween(LocalDateTime start, LocalDateTime end);

    List<PesticideTraceRecordEntity> findByArchivedFalse();
}
