package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.PriceSimulationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PriceSimulationRepository extends JpaRepository<PriceSimulationEntity, Long> {

    List<PriceSimulationEntity> findByProductId(Long productId);
}
