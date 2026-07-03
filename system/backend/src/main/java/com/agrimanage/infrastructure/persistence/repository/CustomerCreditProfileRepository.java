package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.CustomerCreditProfileEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CustomerCreditProfileRepository extends JpaRepository<CustomerCreditProfileEntity, Long> {

    Optional<CustomerCreditProfileEntity> findByCustomerId(Long customerId);
}
