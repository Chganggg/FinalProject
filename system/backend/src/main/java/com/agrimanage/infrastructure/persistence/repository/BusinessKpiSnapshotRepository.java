package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.BusinessKpiSnapshotEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface BusinessKpiSnapshotRepository extends JpaRepository<BusinessKpiSnapshotEntity, Long> {

    List<BusinessKpiSnapshotEntity> findBySnapshotDate(LocalDate snapshotDate);

    List<BusinessKpiSnapshotEntity> findBySalesPerson(String salesPerson);

    List<BusinessKpiSnapshotEntity> findByRegion(String region);
}
