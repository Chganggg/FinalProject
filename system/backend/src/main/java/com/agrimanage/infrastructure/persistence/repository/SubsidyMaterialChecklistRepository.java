package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.SubsidyMaterialChecklistEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface SubsidyMaterialChecklistRepository extends JpaRepository<SubsidyMaterialChecklistEntity, Long> {
    List<SubsidyMaterialChecklistEntity> findBySubsidyId(Long subsidyId);
}
