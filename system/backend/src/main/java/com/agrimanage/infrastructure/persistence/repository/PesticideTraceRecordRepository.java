package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.PesticideTraceRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface PesticideTraceRecordRepository extends JpaRepository<PesticideTraceRecordEntity, Long>, JpaSpecificationExecutor<PesticideTraceRecordEntity> {

    List<PesticideTraceRecordEntity> findByBatchNo(String batchNo);

    List<PesticideTraceRecordEntity> findByCustomerId(Long customerId);

    List<PesticideTraceRecordEntity> findByBatchNoContainingIgnoreCaseOrCustomerNameContainingIgnoreCaseOrIdNumberContainingIgnoreCaseOrCooperativeCodeContainingIgnoreCase(
            String batchNo, String customerName, String idNumber, String cooperativeCode);

    List<PesticideTraceRecordEntity> findBySaleDateBetween(LocalDate start, LocalDate end);

    List<PesticideTraceRecordEntity> findByArchivedFalse();
}
