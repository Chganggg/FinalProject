package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.SalesPerformanceRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SalesPerformanceRecordRepository extends JpaRepository<SalesPerformanceRecordEntity, Long> {

    List<SalesPerformanceRecordEntity> findBySalesPersonAndPeriod(String salesPerson, String period);

    List<SalesPerformanceRecordEntity> findByPeriod(String period);
}
