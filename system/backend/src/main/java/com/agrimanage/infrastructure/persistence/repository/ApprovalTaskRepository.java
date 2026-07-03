package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.ApprovalTaskEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ApprovalTaskRepository extends JpaRepository<ApprovalTaskEntity, Long> {

    List<ApprovalTaskEntity> findByFlowId(Long flowId);

    List<ApprovalTaskEntity> findByApproverAndStatus(String approver, String status);

    List<ApprovalTaskEntity> findByFlowIdAndStepOrder(Long flowId, Integer stepOrder);
}
