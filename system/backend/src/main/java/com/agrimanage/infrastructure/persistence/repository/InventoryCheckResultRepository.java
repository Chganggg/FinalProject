package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.InventoryCheckResultEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InventoryCheckResultRepository extends JpaRepository<InventoryCheckResultEntity, Long> {

    List<InventoryCheckResultEntity> findByTaskId(Long taskId);
}
