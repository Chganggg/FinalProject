package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.ApprovalFlowEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ApprovalFlowRepository extends JpaRepository<ApprovalFlowEntity, Long> {

    List<ApprovalFlowEntity> findByStatus(String status);

    List<ApprovalFlowEntity> findByBusinessTypeAndBusinessId(String businessType, String businessId);

    List<ApprovalFlowEntity> findByRequestor(String requestor);
}
