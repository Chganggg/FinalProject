package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.DashboardSnapshotEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface DashboardSnapshotRepository extends JpaRepository<DashboardSnapshotEntity, Long> {

    Optional<DashboardSnapshotEntity> findTop1ByOrderBySnapshotTimeDesc();

    List<DashboardSnapshotEntity> findBySnapshotTimeBetween(LocalDateTime start, LocalDateTime end);
}
