package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.ProfitSnapshotEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ProfitSnapshotRepository extends JpaRepository<ProfitSnapshotEntity, Long> {

    List<ProfitSnapshotEntity> findBySnapshotDate(LocalDate snapshotDate);

    List<ProfitSnapshotEntity> findBySnapshotDateBetween(LocalDate start, LocalDate end);
}
