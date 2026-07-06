package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.audit.AuditService;
import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.ApprovalActionEntity;
import com.agrimanage.infrastructure.persistence.entity.ApprovalFlowEntity;
import com.agrimanage.infrastructure.persistence.entity.ApprovalTaskEntity;
import com.agrimanage.infrastructure.persistence.entity.CustomerCreditProfileEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryLockEntity;
import com.agrimanage.infrastructure.persistence.entity.OperationLockEntity;
import com.agrimanage.infrastructure.persistence.entity.SalesCreditApplicationEntity;
import com.agrimanage.infrastructure.persistence.repository.ApprovalActionRepository;
import com.agrimanage.infrastructure.persistence.repository.ApprovalFlowRepository;
import com.agrimanage.infrastructure.persistence.repository.ApprovalTaskRepository;
import com.agrimanage.infrastructure.persistence.repository.CustomerCreditProfileRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryLockRepository;
import com.agrimanage.infrastructure.persistence.repository.OperationLockRepository;
import com.agrimanage.infrastructure.persistence.repository.SalesCreditApplicationRepository;
import com.agrimanage.infrastructure.persistence.repository.UserRepository;
import com.agrimanage.interfaces.dto.ApprovalActionRequest;
import com.agrimanage.interfaces.dto.ApprovalResponse;
import com.agrimanage.interfaces.dto.ApprovalStatisticsResponse;
import com.agrimanage.interfaces.dto.ApprovalTaskResponse;
import com.agrimanage.interfaces.dto.ApprovalTransferRequest;
import com.agrimanage.interfaces.dto.CreateApprovalRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.service.ApprovalService;
import com.agrimanage.interfaces.service.NotificationService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ApprovalServiceImpl implements ApprovalService {

    private final ApprovalFlowRepository flowRepository;
    private final ApprovalTaskRepository taskRepository;
    private final ApprovalActionRepository actionRepository;
    private final InventoryLockRepository lockRepository;
    private final OperationLockRepository operationLockRepository;
    private final SalesCreditApplicationRepository creditApplicationRepository;
    private final CustomerCreditProfileRepository creditProfileRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    @Override
    @Transactional
    public ApprovalResponse createApproval(CreateApprovalRequest req) {
        if (req.getApprovers() == null || req.getApprovers().isEmpty()) {
            throw BusinessException.badRequest("审批人列表不能为空");
        }

        ApprovalFlowEntity flow = new ApprovalFlowEntity();
        flow.setBusinessType(req.getBusinessType());
        flow.setBusinessId(req.getBusinessId());
        flow.setTitle(req.getTitle());
        flow.setDescription(req.getDescription());
        flow.setRequestor(getCurrentUsername());
        flow.setStatus("PENDING");
        flow.setCurrentStep(0);
        flow.setTotalSteps(req.getApprovers().size());
        flow.setCreatedAt(LocalDateTime.now());
        flow.setUpdatedAt(LocalDateTime.now());
        flow = flowRepository.save(flow);

        for (int i = 0; i < req.getApprovers().size(); i++) {
            ApprovalTaskEntity task = new ApprovalTaskEntity();
            task.setFlowId(flow.getId());
            task.setApprover(req.getApprovers().get(i));
            task.setStepOrder(i + 1);
            task.setStatus(i == 0 ? "PENDING" : "WAITING");
            task.setCreatedAt(LocalDateTime.now());
            taskRepository.save(task);
            if ("PENDING".equals(task.getStatus())) {
                notifyApprover(task.getApprover(), flow);
            }
        }

        auditService.logCreate(getCurrentUsername(), "APPROVAL", String.valueOf(flow.getId()),
                "创建审批: " + req.getTitle());
        return toApprovalResponse(flow);
    }

    @Override
    public PageResponse<ApprovalResponse> listPending(int page, int size) {
        String username = getCurrentUsername();
        List<Long> flowIds = taskRepository.findByApproverAndStatus(username, "PENDING").stream()
                .map(ApprovalTaskEntity::getFlowId)
                .distinct()
                .collect(Collectors.toList());

        List<ApprovalFlowEntity> flows = flowIds.stream()
                .map(id -> flowRepository.findById(id).orElse(null))
                .filter(flow -> flow != null && "PENDING".equals(flow.getStatus()))
                .sorted(this::compareNewestFirst)
                .collect(Collectors.toList());
        return page(flows, page, size);
    }

    @Override
    public PageResponse<ApprovalResponse> list(int page, int size, String status) {
        String username = getCurrentUsername();
        Set<String> statuses = status == null || status.isBlank()
                ? Set.of()
                : Arrays.stream(status.split(","))
                        .map(String::trim)
                        .filter(s -> !s.isBlank())
                        .collect(Collectors.toSet());

        List<ApprovalFlowEntity> flows = flowRepository.findAll().stream()
                .filter(flow -> statuses.isEmpty() || statuses.contains(flow.getStatus()))
                .filter(flow -> canViewFlow(username, flow))
                .sorted(this::compareNewestFirst)
                .collect(Collectors.toList());
        return page(flows, page, size);
    }

    @Override
    public ApprovalResponse getById(Long id) {
        ApprovalFlowEntity flow = flowRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("审批流", id));
        if (!canViewFlow(getCurrentUsername(), flow)) {
            throw BusinessException.forbidden("无权查看该审批");
        }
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

        ApprovalTaskEntity currentTask = currentPendingTask(flow);
        String username = getCurrentUsername();
        currentTask.setStatus("APPROVED");
        currentTask.setComment(req == null ? null : req.getComment());
        currentTask.setDecidedAt(LocalDateTime.now());
        taskRepository.save(currentTask);
        recordAction(currentTask.getId(), "APPROVE", currentTask.getComment(), username);

        if (flow.getCurrentStep() + 1 >= flow.getTotalSteps()) {
            flow.setStatus("APPROVED");
            flow.setCurrentStep(flow.getTotalSteps());
            flow.setUpdatedAt(LocalDateTime.now());
            flowRepository.save(flow);
            applyApprovedAction(id);
        } else {
            flow.setCurrentStep(flow.getCurrentStep() + 1);
            flow.setUpdatedAt(LocalDateTime.now());
            flowRepository.save(flow);
            taskRepository.findByFlowIdAndStepOrder(id, flow.getCurrentStep() + 1).forEach(task -> {
                task.setStatus("PENDING");
                taskRepository.save(task);
                notifyApprover(task.getApprover(), flow);
            });
        }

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

        ApprovalTaskEntity currentTask = currentPendingTask(flow);
        String username = getCurrentUsername();
        currentTask.setStatus("REJECTED");
        currentTask.setComment(req == null ? null : req.getComment());
        currentTask.setDecidedAt(LocalDateTime.now());
        taskRepository.save(currentTask);
        recordAction(currentTask.getId(), "REJECT", currentTask.getComment(), username);

        flow.setStatus("REJECTED");
        flow.setUpdatedAt(LocalDateTime.now());
        flowRepository.save(flow);
        applyRejectedAction(flow, username);

        auditService.log(username, "REJECT", "APPROVAL", String.valueOf(id),
                "审批驳回: " + (currentTask.getComment() == null ? "" : currentTask.getComment()), null);
    }

    @Override
    @Transactional
    public void transfer(Long id, ApprovalTransferRequest req) {
        ApprovalFlowEntity flow = flowRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("审批流", id));
        if (!"PENDING".equals(flow.getStatus())) {
            throw BusinessException.badRequest("审批流状态不允许操作: " + flow.getStatus());
        }

        ApprovalTaskEntity currentTask = currentPendingTask(flow);
        String username = getCurrentUsername();
        currentTask.setStatus("TRANSFERRED");
        currentTask.setComment("转交给 " + req.getNewApprover());
        currentTask.setDecidedAt(LocalDateTime.now());
        taskRepository.save(currentTask);
        recordAction(currentTask.getId(), "TRANSFER",
                "转交给 " + req.getNewApprover() + " " + req.getComment(), username);

        ApprovalTaskEntity newTask = new ApprovalTaskEntity();
        newTask.setFlowId(id);
        newTask.setApprover(req.getNewApprover());
        newTask.setStepOrder(currentTask.getStepOrder());
        newTask.setStatus("PENDING");
        newTask.setCreatedAt(LocalDateTime.now());
        taskRepository.save(newTask);
        notifyApprover(newTask.getApprover(), flow);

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
            if ("PENDING".equals(task.getStatus()) || "WAITING".equals(task.getStatus())) {
                task.setStatus("CANCELLED");
                taskRepository.save(task);
            }
        });
        auditService.log(username, "CANCEL", "APPROVAL", String.valueOf(id), "取消审批", null);
    }

    @Override
    public List<ApprovalResponse> getByBusiness(String businessType, String businessId) {
        return flowRepository.findByBusinessTypeAndBusinessId(businessType, businessId)
                .stream()
                .filter(flow -> canViewFlow(getCurrentUsername(), flow))
                .map(this::toApprovalResponse)
                .collect(Collectors.toList());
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
            throw BusinessException.badRequest("审批未完成，无法执行业务动作");
        }

        String businessType = flow.getBusinessType();
        String businessId = flow.getBusinessId();
        if ("EXPIRY_UNLOCK".equals(businessType)) {
            lockRepository.findByBatchId(Long.valueOf(businessId)).forEach(this::releaseExpiryLock);
        } else if ("FIFO_OVERRIDE".equals(businessType)
                || "NEGATIVE_STOCK_OVERRIDE".equals(businessType)
                || "TOXICITY_LOCATION_OVERRIDE".equals(businessType)) {
            OperationLockEntity lock = new OperationLockEntity();
            lock.setBusinessType(businessType);
            lock.setBusinessId(businessId);
            lock.setLockType("APPROVED_OVERRIDE");
            lock.setLockedBy(getCurrentUsername());
            lock.setLockedAt(LocalDateTime.now());
            operationLockRepository.save(lock);
        } else if ("CREDIT_APPLICATION".equals(businessType)) {
            approveCreditApplication(Long.valueOf(businessId), getCurrentUsername());
        }

        auditService.log(getCurrentUsername(), "APPLY_APPROVED", "APPROVAL",
                String.valueOf(id), "执行审批业务动作: " + businessType, null);
    }

    private ApprovalTaskEntity currentPendingTask(ApprovalFlowEntity flow) {
        String username = getCurrentUsername();
        return taskRepository.findByFlowIdAndStepOrder(flow.getId(), flow.getCurrentStep() + 1).stream()
                .filter(t -> "PENDING".equals(t.getStatus()) && username.equals(t.getApprover()))
                .findFirst()
                .orElseThrow(() -> BusinessException.forbidden("您不是当前审批人"));
    }

    private void releaseExpiryLock(InventoryLockEntity lock) {
        if ("EXPIRY".equals(lock.getLockType())) {
            lock.setReleasedAt(LocalDateTime.now());
            lockRepository.save(lock);
        }
    }

    private void approveCreditApplication(Long applicationId, String username) {
        SalesCreditApplicationEntity application = creditApplicationRepository.findById(applicationId)
                .orElseThrow(() -> BusinessException.notFound("赊销申请", applicationId));
        if ("APPROVED".equals(application.getStatus())) {
            return;
        }
        if (!"PENDING".equals(application.getStatus())) {
            throw BusinessException.badRequest("赊销申请状态不允许审批通过: " + application.getStatus());
        }

        CustomerCreditProfileEntity profile = creditProfileRepository.findByCustomerId(application.getCustomerId())
                .orElseGet(() -> createDefaultCreditProfile(application.getCustomerId()));
        BigDecimal amount = application.getCreditAmount() == null ? BigDecimal.ZERO : application.getCreditAmount();
        BigDecimal used = profile.getUsedCredit() == null ? BigDecimal.ZERO : profile.getUsedCredit();
        BigDecimal limit = profile.getCreditLimit() == null ? BigDecimal.ZERO : profile.getCreditLimit();
        BigDecimal newUsed = used.add(amount);
        if (limit.compareTo(BigDecimal.ZERO) > 0 && newUsed.compareTo(limit) > 0) {
            throw BusinessException.badRequest("审批通过后将超过客户信用额度，需要先调整额度或老板解锁");
        }

        profile.setUsedCredit(newUsed);
        profile.setAvailableCredit(limit.subtract(newUsed));
        profile.setUpdatedAt(LocalDateTime.now());
        creditProfileRepository.save(profile);

        application.setStatus("APPROVED");
        application.setApprovedBy(username);
        creditApplicationRepository.save(application);
    }

    private void applyRejectedAction(ApprovalFlowEntity flow, String username) {
        if ("CREDIT_APPLICATION".equals(flow.getBusinessType())) {
            creditApplicationRepository.findById(Long.valueOf(flow.getBusinessId())).ifPresent(application -> {
                application.setStatus("REJECTED");
                application.setApprovedBy(username);
                creditApplicationRepository.save(application);
            });
        }
    }

    private CustomerCreditProfileEntity createDefaultCreditProfile(Long customerId) {
        CustomerCreditProfileEntity profile = new CustomerCreditProfileEntity();
        profile.setCustomerId(customerId);
        profile.setCreditLimit(new BigDecimal("10000"));
        profile.setAvailableCredit(new BigDecimal("10000"));
        profile.setUsedCredit(BigDecimal.ZERO);
        profile.setCreditDays(60);
        profile.setStatus("NORMAL");
        profile.setWarningThreshold(80);
        profile.setCreatedAt(LocalDateTime.now());
        profile.setUpdatedAt(LocalDateTime.now());
        return creditProfileRepository.save(profile);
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

    private boolean canViewFlow(String username, ApprovalFlowEntity flow) {
        if ("admin".equals(username) || "boss".equals(username)) {
            return true;
        }
        if (username.equals(flow.getRequestor())) {
            return true;
        }
        return taskRepository.findByFlowId(flow.getId()).stream()
                .anyMatch(task -> username.equals(task.getApprover()));
    }

    private void notifyApprover(String approver, ApprovalFlowEntity flow) {
        userRepository.findByUsername(approver).ifPresent(user ->
                notificationService.createNotification(user.getId(),
                        "待审批: " + flow.getTitle(),
                        "来自 " + flow.getRequestor() + " 的 " + flow.getBusinessType() + " 审批请求",
                        "APPROVAL",
                        flow.getBusinessType(),
                        flow.getBusinessId()));
    }

    private PageResponse<ApprovalResponse> page(List<ApprovalFlowEntity> flows, int page, int size) {
        int start = page * size;
        int end = Math.min(start + size, flows.size());
        List<ApprovalResponse> content = flows.subList(Math.min(start, flows.size()), end)
                .stream()
                .map(this::toApprovalResponse)
                .collect(Collectors.toList());

        PageResponse<ApprovalResponse> resp = new PageResponse<>();
        resp.setContent(content);
        resp.setPage(page);
        resp.setSize(size);
        resp.setTotalElements(flows.size());
        resp.setTotalPages((int) Math.ceil((double) flows.size() / size));
        return resp;
    }

    private int compareNewestFirst(ApprovalFlowEntity a, ApprovalFlowEntity b) {
        LocalDateTime ac = a.getCreatedAt();
        LocalDateTime bc = b.getCreatedAt();
        if (ac == null && bc == null) {
            return 0;
        }
        if (ac == null) {
            return 1;
        }
        if (bc == null) {
            return -1;
        }
        return bc.compareTo(ac);
    }

    private ApprovalResponse toApprovalResponse(ApprovalFlowEntity flow) {
        List<ApprovalTaskResponse> taskResponses = taskRepository.findByFlowId(flow.getId())
                .stream()
                .map(task -> {
                    ApprovalTaskResponse tr = new ApprovalTaskResponse();
                    tr.setId(task.getId());
                    tr.setApprover(task.getApprover());
                    tr.setStepOrder(task.getStepOrder());
                    tr.setStatus(task.getStatus());
                    tr.setComment(task.getComment());
                    tr.setCreatedAt(task.getCreatedAt());
                    tr.setDecidedAt(task.getDecidedAt());
                    return tr;
                })
                .collect(Collectors.toList());

        ApprovalResponse resp = new ApprovalResponse();
        resp.setId(flow.getId());
        resp.setBusinessType(flow.getBusinessType());
        resp.setBusinessId(flow.getBusinessId());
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

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
