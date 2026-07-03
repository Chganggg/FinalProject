package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.SupplierQualificationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface SupplierQualificationRepository extends JpaRepository<SupplierQualificationEntity, Long> {

    List<SupplierQualificationEntity> findBySupplierId(Long supplierId);

    List<SupplierQualificationEntity> findBySupplierIdAndExpiryDateBefore(Long supplierId, LocalDate date);

    List<SupplierQualificationEntity> findBySupplierIdAndStatus(Long supplierId, String status);
}
