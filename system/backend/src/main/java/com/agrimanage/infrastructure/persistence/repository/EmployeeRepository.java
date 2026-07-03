package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.EmployeeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeRepository extends JpaRepository<EmployeeEntity, Long> {

    Optional<EmployeeEntity> findByUserId(Long userId);

    List<EmployeeEntity> findByDepartment(String department);
}
