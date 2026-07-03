package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.audit.AuditService;
import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.ApprovalActionEntity;
import com.agrimanage.infrastructure.persistence.entity.ApprovalFlowEntity;
import com.agrimanage.infrastructure.persistence.entity.ApprovalTaskEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryLockEntity;
import com.agrimanage.infrastructure.persistence.entity.OperationLockEntity;
import com.agrimanage.infrastructure.persistence.repository.ApprovalActionRepository;
import com.agrimanage.infrastructure.persistence.repository.ApprovalFlowRepository;
import com.agrimanage.infrastructure.persistence.repository.ApprovalTaskRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryLockRepository;
import com.agrimanage.infrastructure.persistence.repository.OperationLockRepository;
import com.agrimanage.interfaces.dto.ApprovalActionRequest;
import com.agrimanage.interfaces.dto.ApprovalResponse;
import com.agrimanage.interfaces.dto.ApprovalStatisticsResponse;
import com.agrimanage.interfaces.dto.ApprovalTaskResponse;
import com.agrimanage.interfaces.dto.ApprovalTransferRequest;
import com.agrimanage.interfaces.dto.CreateApprovalRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.service.ApprovalService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ApprovalServiceImpl implements ApprovalService {

    private final ApprovalFlowRepository flowRepository;
    private final ApprovalTaskRepository taskRepository;
    private final ApprovalActionRepository actionRepository;
    private final InventoryLockRepository lockRepository;
    private final OperationLockRepository operationLockRepository;
    private final AuditService auditService;

    @Override
    @Transactional
    public ApprovalResponse createApproval(CreateApprovalRequest req) {
        if (req.getApprovers() == null || req.getApprovers().isEmpty()) {
            throw BusinessException.badRequest("审批人列表不能为空");
        }

        ApprovalFlowEntity flow = new ApprovalFlowEntity();
        flow.setBusinessType(req.getBusinessType());
        flow.setBusinessId(String.valueOf(Long.valueOf(req.getBusinessId())));
        flow.setTitle(req.getTitle());
        flow.setDescription(req.getDescription());
        flow.setRequestor(getCurrentUsername());
        flow.setStatus("PENDING");
        flow.setCurrentStep(0);
        flow.setTotalSteps(req.getApprovers().size());
        flow.setCreatedAt(LocalDateTime.now());
        flowRepository.save(flow);

        for (int i = 0; i < req.getApprovers().size(); i++) {
            ApprovalTaskEntity task = new ApprovalTaskEntity();
            task.setFlowId(flow.getId());
            task.setApprover(req.getApprovers().get(i));
            task.setStepOrder(i + 1);
            task.setStatus(i == 0 ? "PENDING" : "WAITING");
            task.setCreatedAt(LocalDateTime.now());
            taskRepository.save(task);
        }

        auditService.logCreate(getCurrentUsername(), "APPROVAL", String.valueOf(flow.getId()),
                "创建审批: " + req.getTitle());

        return toApprovalResponse(flow);
    }

    @Override
    public PageResponse<ApprovalResponse> listPending(int page, int size) {
        String username = getCurrentUsername();
        List<ApprovalTaskEntity> pendingTasks = taskRepository.findAll().stream()
                .filter(t -> "PENDING".equals(t.getStatus()) && username.equals(t.getApprover()))
                .collect(Collectors.toList());

        List<Long> flowIds = pendingTasks.stream()
                .map(ApprovalTaskEntity::getFlowId).distinct().collect(Collectors.toList());

        List<ApprovalResponse> allFlows = flowIds.stream()
                .map(fid -> flowRepository.findById(fid).orElse(null))
                .filter(f -> f != null)
                .map(this::toApprovalResponse)
                .collect(Collectors.toList());

        int start = page * size;
        int end = Math.min(start + size, allFlows.size());
        List<ApprovalResponse> paged = allFlows.subList(Math.min(start, allFlows.size()), end);

        PageResponse<ApprovalResponse> resp = new PageResponse<>();
        resp.setContent(paged);
        resp.setPage(page);
        resp.setSize(size);
        resp.setTotalElements(allFlows.size());
        resp.setTotalPages((int) Math.ceil((double) allFlows.size() / size));
        return resp;
    }

    @Override
    public ApprovalResponse getById(Long id) {
        ApprovalFlowEntity flow = flowRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("审批流", id));
        return toApprovalResponse(flow);
    }

    @Override
    @Transactional
    public void approve(Long id, ApprovalActionRequest req) {
        ApprovalFlowEntity flow = flowRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("审批流", id));
        if (!"PENDING".equals(flow.getStatus())) {
            throw BusinessException.badRequest("审批流状态不允许操作: " + flow.getStatus());
        }

        String username = getCurrentUsername();
        ApprovalTaskEntity currentTask = taskRepository.findByFlowIdAndStepOrder(
                id, flow.getCurrentStep() + 1).stream()
                .filter(t -> "PENDING".equals(t.getStatus()) && username.equals(t.getApprover()))
                .findFirst()
                .orElseThrow(() -> BusinessException.forbidden("您不是当前审批人"));

        currentTask.setStatus("APPROVED");
        currentTask.setComment(req.getComment());
        currentTask.setDecidedAt(LocalDateTime.now());
        taskRepository.save(currentTask);

        recordAction(currentTask.getId(), "APPROVE", req.getComment(), username);

        if (flow.getCurrentStep() + 1 >= flow.getTotalSteps()) {
            flow.setStatus("APPROVED");
            flow.setCurrentStep(flow.getTotalSteps());
            applyApprovedAction(id);
        } else {
            flow.setCurrentStep(flow.getCurrentStep() + 1);
            taskRepository.findByFlowIdAndStepOrder(id, flow.getCurrentStep() + 1)
                    .forEach(t -> { t.setStatus("PENDING"); taskRepository.save(t); });
        }
        flow.setUpdatedAt(LocalDateTime.now());
        flowRepository.save(flow);

        auditService.logApprove(username, "APPROVAL", String.valueOf(id), "审批通过");
    }

    @Override
    @Transactional
    public void reject(Long id, ApprovalActionRequest req) {
        ApprovalFlowEntity flow = flowRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("审批流", id));
        if (!"PENDING".equals(flow.getStatus())) {
            throw BusinessException.badRequest("审批流状态不允许操作: " + flow.getStatus());
        }

        String username = getCurrentUsername();
        ApprovalTaskEntity currentTask = taskRepository.findByFlowIdAndStepOrder(
                id, flow.getCurrentStep() + 1).stream()
                .filter(t -> "PENDING".equals(t.getStatus()) && username.equals(t.getApprover()))
                .findFirst()
                .orElseThrow(() -> BusinessException.forbidden("您不是当前审批人"));

        currentTask.setStatus("REJECTED");
        currentTask.setComment(req.getComment());
        currentTask.setDecidedAt(LocalDateTime.now());
        taskRepository.save(currentTask);

        recordAction(currentTask.getId(), "REJECT", req.getComment(), username);

        flow.setStatus("REJECTED");
        flow.setUpdatedAt(LocalDateTime.now());
        flowRepository.save(flow);

        auditService.log(username, "REJECT", "APPROVAL", String.valueOf(id),
                "审批拒绝: " + req.getComment(), null);
    }

    @Override
    @Transactional
    public void transfer(Long id, ApprovalTransferRequest req) {
        ApprovalFlowEntity flow = flowRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("审批流", id));
        if (!"PENDING".equals(flow.getStatus())) {
            throw BusinessException.badRequest("审批流状态不允许操作: " + flow.getStatus());
        }

        String username = getCurrentUsername();
        ApprovalTaskEntity currentTask = taskRepository.findByFlowIdAndStepOrder(
                id, flow.getCurrentStep() + 1).stream()
                .filter(t -> "PENDING".equals(t.getStatus()) && username.equals(t.getApprover()))
                .findFirst()
                .orElseThrow(() -> BusinessException.forbidden("您不是当前审批人"));

        currentTask.setStatus("TRANSFERRED");
        currentTask.setComment("转交给: " + req.getNewApprover());
        currentTask.setDecidedAt(LocalDateTime.now());
        taskRepository.save(currentTask);

        recordAction(currentTask.getId(), "TRANSFER",
                "转交给: " + req.getNewApprover() + " " + req.getComment(), username);

        ApprovalTaskEntity newTask = new ApprovalTaskEntity();
        newTask.setFlowId(id);
        newTask.setApprover(req.getNewApprover());
        newTask.setStepOrder(currentTask.getStepOrder());
        newTask.setStatus("PENDING");
        newTask.setCreatedAt(LocalDateTime.now());
        taskRepository.save(newTask);

        auditService.log(username, "TRANSFER", "APPROVAL", String.valueOf(id),
                "审批转交: " + username + " -> " + req.getNewApprover(), null);
    }

    @Override
    @Transactional
    public void cancel(Long id) {
        ApprovalFlowEntity flow = flowRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("审批流", id));
        if (!"PENDING".equals(flow.getStatus())) {
            throw BusinessException.badRequest("审批流状态不允许取消: " + flow.getStatus());
        }

        String username = getCurrentUsername();
        if (!username.equals(flow.getRequestor())) {
            throw BusinessException.forbidden("只有发起人可以取消审批");
        }

        flow.setStatus("CANCELLED");
        flow.setUpdatedAt(LocalDateTime.now());
        flowRepository.save(flow);

        taskRepository.findByFlowId(id).forEach(task -> {
            if ("PENDING".equals(task.getStatus())) {
                task.setStatus("CANCELLED");
                taskRepository.save(task);
            }
        });

        auditService.log(username, "CANCEL", "APPROVAL", String.valueOf(id), "取消审批", null);
    }

    @Override
    public List<ApprovalResponse> getByBusiness(String businessType, String businessId) {
        List<ApprovalFlowEntity> flows = flowRepository.findAll().stream()
                .filter(f -> businessType.equals(f.getBusinessType())
                        && String.valueOf(f.getBusinessId()).equals(businessId))
                .collect(Collectors.toList());
        return flows.stream().map(this::toApprovalResponse).collect(Collectors.toList());
    }

    @Override
    public ApprovalStatisticsResponse getStatistics() {
        List<ApprovalFlowEntity> all = flowRepository.findAll();
        long pending = all.stream().filter(f -> "PENDING".equals(f.getStatus())).count();
        long approved = all.stream().filter(f -> "APPROVED".equals(f.getStatus())).count();
        long rejected = all.stream().filter(f -> "REJECTED".equals(f.getStatus())).count();

        Map<String, Long> byType = new HashMap<>();
        all.forEach(f -> byType.merge(f.getBusinessType(), 1L, Long::sum));

        ApprovalStatisticsResponse resp = new ApprovalStatisticsResponse();
        resp.setPendingCount(pending);
        resp.setApprovedCount(approved);
        resp.setRejectedCount(rejected);
        resp.setCountByType(byType);
        return resp;
    }

    @Override
    @Transactional
    public void applyApprovedAction(Long id) {
        ApprovalFlowEntity flow = flowRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("审批流", id));
        if (!"APPROVED".equals(flow.getStatus())) {
            throw BusinessException.badRequest("审批未完成，无法执行业务操作");
        }

        String bt = flow.getBusinessType();
        String bid = flow.getBusinessId();

        if ("EXPIRY_UNLOCK".equals(bt)) {
            lockRepository.findByBatchId(Long.valueOf(bid)).forEach(lock -> {
                if ("EXPIRY".equals(lock.getLockType())) {
                    lock.setReleasedAt(LocalDateTime.now());
                    lockRepository.save(lock);
                }
            });
        } else if ("FIFO_OVERRIDE".equals(bt)
                || "NEGATIVE_STOCK_OVERRIDE".equals(bt)
                || "TOXICITY_LOCATION_OVERRIDE".equals(bt)) {
            OperationLockEntity ol = new OperationLockEntity();
            ol.setBusinessType(bt);
            ol.setBusinessId(String.valueOf(bid));
            ol.setLockType("APPROVED_OVERRIDE");
            ol.setLockedBy(getCurrentUsername());
            ol.setLockedAt(LocalDateTime.now());
            operationLockRepository.save(ol);
        }

        auditService.log(getCurrentUsername(), "APPLY_APPROVED", "APPROVAL",
                String.valueOf(id), "执行审批业务操作: " + bt, null);
    }

    private void recordAction(Long taskId, String actionType, String comment, String operator) {
        ApprovalActionEntity action = new ApprovalActionEntity();
        action.setTaskId(taskId);
        action.setAction(actionType);
        action.setComment(comment);
        action.setOperator(operator);
        action.setCreatedAt(LocalDateTime.now());
        actionRepository.save(action);
    }

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private ApprovalResponse toApprovalResponse(ApprovalFlowEntity flow) {
        List<ApprovalTaskResponse> taskResponses = taskRepository.findByFlowId(flow.getId())
                .stream().map(t -> {
                    ApprovalTaskResponse tr = new ApprovalTaskResponse();
                    tr.setId(t.getId());
                    tr.setApprover(t.getApprover());
                    tr.setStepOrder(t.getStepOrder());
                    tr.setStatus(t.getStatus());
                    tr.setComment(t.getComment());
                    tr.setCreatedAt(t.getCreatedAt());
                    tr.setDecidedAt(t.getDecidedAt());
                    return tr;
                }).collect(Collectors.toList());

        ApprovalResponse resp = new ApprovalResponse();
        resp.setId(flow.getId());
        resp.setBusinessType(flow.getBusinessType());
        resp.setBusinessId(String.valueOf(flow.getBusinessId()));
        resp.setTitle(flow.getTitle());
        resp.setDescription(flow.getDescription());
        resp.setRequestor(flow.getRequestor());
        resp.setStatus(flow.getStatus());
        resp.setCurrentStep(flow.getCurrentStep());
        resp.setTotalSteps(flow.getTotalSteps());
        resp.setTasks(taskResponses);
        resp.setCreatedAt(flow.getCreatedAt());
        return resp;
    }
}
