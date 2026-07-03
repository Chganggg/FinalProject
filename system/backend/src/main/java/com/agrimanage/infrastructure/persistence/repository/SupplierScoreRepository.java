package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.SupplierScoreEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SupplierScoreRepository extends JpaRepository<SupplierScoreEntity, Long> {

    List<SupplierScoreEntity> findBySupplierId(Long supplierId);

    List<SupplierScoreEntity> findBySupplierIdOrderByCreatedAtDesc(Long supplierId);
}
