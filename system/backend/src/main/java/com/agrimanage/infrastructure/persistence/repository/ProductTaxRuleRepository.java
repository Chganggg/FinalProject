package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.ProductTaxRuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProductTaxRuleRepository extends JpaRepository<ProductTaxRuleEntity, Long> {

    Optional<ProductTaxRuleEntity> findByProductIdAndIsActiveTrue(Long productId);
}
