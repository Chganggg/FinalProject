package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.audit.AuditService;
import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.AccountsReceivableEntity;
import com.agrimanage.infrastructure.persistence.entity.CreditUnlockRecordEntity;
import com.agrimanage.infrastructure.persistence.entity.CustomerEntity;
import com.agrimanage.infrastructure.persistence.entity.CustomerCreditProfileEntity;
import com.agrimanage.infrastructure.persistence.entity.CustomerReceivableEntity;
import com.agrimanage.infrastructure.persistence.entity.SalesCreditApplicationEntity;
import com.agrimanage.infrastructure.persistence.repository.AccountsReceivableRepository;
import com.agrimanage.infrastructure.persistence.repository.CreditUnlockRecordRepository;
import com.agrimanage.infrastructure.persistence.repository.CustomerCreditProfileRepository;
import com.agrimanage.infrastructure.persistence.repository.CustomerReceivableRepository;
import com.agrimanage.infrastructure.persistence.repository.CustomerRepository;
import com.agrimanage.infrastructure.persistence.repository.SalesCreditApplicationRepository;
import com.agrimanage.interfaces.dto.BossUnlockRequest;
import com.agrimanage.interfaces.dto.CreateApprovalRequest;
import com.agrimanage.interfaces.dto.CreditApplicationRequest;
import com.agrimanage.interfaces.dto.CreditApplicationResponse;
import com.agrimanage.interfaces.dto.CreditCheckResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.service.ApprovalService;
import com.agrimanage.interfaces.service.CreditService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CreditServiceImpl implements CreditService {

    private final SalesCreditApplicationRepository creditApplicationRepository;
    private final CustomerCreditProfileRepository creditProfileRepository;
    private final CustomerRepository customerRepository;
    private final CustomerReceivableRepository customerReceivableRepository;
    private final AccountsReceivableRepository accountsReceivableRepository;
    private final CreditUnlockRecordRepository creditUnlockRecordRepository;
    private final ApprovalService approvalService;
    private final AuditService auditService;

    @Override
    @Transactional
    public CreditApplicationResponse apply(CreditApplicationRequest req) {
        String username = getCurrentUsername();

        // 1. Get customer credit profile
        CustomerCreditProfileEntity profile = creditProfileRepository.findByCustomerId(req.getCustomerId())
                .orElseGet(() -> createDefaultProfile(req.getCustomerId()));

        // 2. Check if credit profile is LOCKED
        if ("LOCKED".equals(profile.getStatus())) {
            throw BusinessException.badRequest("客户信用账户已被锁定，无法申请赊销");
        }

        // 3. Check overdue: if customer has overdue > 30 days, freeze and reject
        List<CustomerReceivableEntity> overdues = customerReceivableRepository.findByCustomerId(req.getCustomerId());
        LocalDate today = LocalDate.now();
        for (CustomerReceivableEntity receivable : overdues) {
            if (receivable.getDueDate() != null
                    && receivable.getDueDate().isBefore(today.minusDays(30))
                    && receivable.getBalance() != null
                    && receivable.getBalance().compareTo(BigDecimal.ZERO) > 0
                    && !"PAID".equals(receivable.getStatus())) {
                // Freeze the credit profile
                profile.setStatus("LOCKED");
                creditProfileRepository.save(profile);
                auditService.logCreate(username, "CREDIT", profile.getCustomerId().toString(),
                        "客户逾期超过30天，信用账户自动冻结");
                throw BusinessException.badRequest("客户存在逾期超过30天的未结款项，信用账户已冻结，无法申请赊销");
            }
        }

        // Also check AccountsReceivableEntity for overdue
        List<AccountsReceivableEntity> arList = accountsReceivableRepository.findByCustomerId(req.getCustomerId());
        for (AccountsReceivableEntity ar : arList) {
            if (ar.getDueDate() != null
                    && ar.getDueDate().isBefore(today.minusDays(30))
                    && ar.getBalance() != null
                    && ar.getBalance().compareTo(BigDecimal.ZERO) > 0
                    && !"PAID".equals(ar.getStatus())) {
                profile.setStatus("LOCKED");
                creditProfileRepository.save(profile);
                auditService.logCreate(username, "CREDIT", profile.getCustomerId().toString(),
                        "客户应收账款逾期超过30天，信用账户自动冻结");
                throw BusinessException.badRequest("客户存在逾期超过30天的应收账款，信用账户已冻结，无法申请赊销");
            }
        }

        // 4. Determine approval level and status based on amount
        BigDecimal amount = req.getCreditAmount();
        String status;
        Integer approvalLevel;

        if (amount.compareTo(new BigDecimal("2000")) <= 0) {
            status = "AUTO_APPROVED";
            approvalLevel = 0;
        } else if (amount.compareTo(new BigDecimal("5000")) <= 0) {
            status = "PENDING";
            approvalLevel = 1; // 销售经理审批
        } else if (amount.compareTo(new BigDecimal("50000")) <= 0) {
            status = "PENDING";
            approvalLevel = 2; // 区域经理/老板审批
        } else {
            status = "PENDING";
            approvalLevel = 3; // 老板终审
        }

        // 5. Create credit application
        SalesCreditApplicationEntity application = new SalesCreditApplicationEntity();
        application.setOrderId(req.getOrderId() == null ? 0L : req.getOrderId());
        application.setCustomerId(req.getCustomerId());
        application.setCreditAmount(req.getCreditAmount());
        application.setCreditDays(req.getCreditDays() != null ? req.getCreditDays() : profile.getCreditDays());
        application.setStatus(status);
        application.setApprovalLevel(approvalLevel);
        application.setCreatedAt(LocalDateTime.now());

        application = creditApplicationRepository.save(application);

        // 6. For auto-approved, update credit profile immediately
        if ("AUTO_APPROVED".equals(status)) {
            BigDecimal newUsed = profile.getUsedCredit().add(amount);
            profile.setUsedCredit(newUsed);
            profile.setAvailableCredit(profile.getCreditLimit().subtract(newUsed));
            creditProfileRepository.save(profile);
        } else {
            CreateApprovalRequest approvalRequest = new CreateApprovalRequest();
            approvalRequest.setBusinessType("CREDIT_APPLICATION");
            approvalRequest.setBusinessId(String.valueOf(application.getId()));
            approvalRequest.setTitle("赊销申请审批 - " + customerName(req.getCustomerId()) + " - " + amount + "元");
            approvalRequest.setDescription("客户赊销申请，金额 " + amount + " 元，账期 "
                    + application.getCreditDays() + " 天，审批等级 " + approvalLevel);
            approvalRequest.setApprovers(resolveApprovers(approvalLevel));
            approvalService.createApproval(approvalRequest);
        }

        // 7. Audit log
        CustomerEntity customer = customerRepository.findById(req.getCustomerId())
                .orElseThrow(() -> BusinessException.notFound("客户", req.getCustomerId()));
        auditService.logCreate(username, "CREDIT_APPLICATION", application.getId().toString(),
                String.format("客户[%s]申请赊销金额[%s]元，审批等级[%d]，状态[%s]",
                        customer.getName(), amount, approvalLevel, status));

        return toApplicationResponse(application, customer);
    }

    @Override
    public PageResponse<CreditApplicationResponse> list(int page, int size, String status) {
        List<SalesCreditApplicationEntity> filtered = creditApplicationRepository.findAll().stream()
                .filter(app -> status == null || status.isBlank() || status.equals(app.getStatus()))
                .collect(Collectors.toList());

        List<CreditApplicationResponse> content = filtered.stream()
                .skip((long) page * size)
                .limit(size)
                .map(app -> {
                    CustomerEntity customer = customerRepository.findById(app.getCustomerId()).orElse(null);
                    return toApplicationResponse(app, customer);
                })
                .collect(Collectors.toList());

        PageResponse<CreditApplicationResponse> response = new PageResponse<>();
        response.setContent(content);
        response.setPage(page);
        response.setSize(size);
        response.setTotalElements(filtered.size());
        response.setTotalPages((int) Math.ceil((double) filtered.size() / size));
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public CreditApplicationResponse getById(Long id) {
        SalesCreditApplicationEntity application = creditApplicationRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("赊销申请", id));
        CustomerEntity customer = customerRepository.findById(application.getCustomerId()).orElse(null);
        return toApplicationResponse(application, customer);
    }

    @Override
    @Transactional
    public CreditApplicationResponse approve(Long id, String comment) {
        SalesCreditApplicationEntity application = creditApplicationRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("赊销申请", id));
        if (!"PENDING".equals(application.getStatus())) {
            throw BusinessException.badRequest("只有待审批的赊销申请可以批准");
        }

        CustomerCreditProfileEntity profile = creditProfileRepository.findByCustomerId(application.getCustomerId())
                .orElseGet(() -> createDefaultProfile(application.getCustomerId()));
        BigDecimal amount = application.getCreditAmount() == null ? BigDecimal.ZERO : application.getCreditAmount();
        BigDecimal used = profile.getUsedCredit() == null ? BigDecimal.ZERO : profile.getUsedCredit();
        BigDecimal limit = profile.getCreditLimit() == null ? BigDecimal.ZERO : profile.getCreditLimit();
        BigDecimal newUsed = used.add(amount);
        if (limit.compareTo(BigDecimal.ZERO) > 0 && newUsed.compareTo(limit) > 0) {
            throw BusinessException.badRequest("批准后将超过客户信用额度，需老板解锁或调整额度");
        }

        profile.setUsedCredit(newUsed);
        profile.setAvailableCredit(limit.subtract(newUsed));
        creditProfileRepository.save(profile);

        String username = getCurrentUsername();
        application.setStatus("APPROVED");
        application.setApprovedBy(username);
        creditApplicationRepository.save(application);
        auditService.logUpdate(username, "CREDIT_APPLICATION", String.valueOf(id),
                "批准赊销申请，意见: " + (comment == null ? "" : comment));

        CustomerEntity customer = customerRepository.findById(application.getCustomerId()).orElse(null);
        return toApplicationResponse(application, customer);
    }

    @Override
    @Transactional
    public CreditApplicationResponse reject(Long id, String comment) {
        SalesCreditApplicationEntity application = creditApplicationRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("赊销申请", id));
        if (!"PENDING".equals(application.getStatus())) {
            throw BusinessException.badRequest("只有待审批的赊销申请可以驳回");
        }

        String username = getCurrentUsername();
        application.setStatus("REJECTED");
        application.setApprovedBy(username);
        creditApplicationRepository.save(application);
        auditService.logUpdate(username, "CREDIT_APPLICATION", String.valueOf(id),
                "驳回赊销申请，意见: " + (comment == null ? "" : comment));

        CustomerEntity customer = customerRepository.findById(application.getCustomerId()).orElse(null);
        return toApplicationResponse(application, customer);
    }

    @Override
    public CreditCheckResponse check(Long customerId, BigDecimal amount) {
        if (customerId == null) {
            throw BusinessException.badRequest("客户ID不能为空");
        }
        if (amount == null) {
            amount = BigDecimal.ZERO;
        }
        CustomerCreditProfileEntity profile = creditProfileRepository.findByCustomerId(customerId)
                .orElseGet(() -> createDefaultProfile(customerId));

        BigDecimal usedCredit = profile.getUsedCredit() != null ? profile.getUsedCredit() : BigDecimal.ZERO;
        BigDecimal creditLimit = profile.getCreditLimit() != null ? profile.getCreditLimit() : BigDecimal.ZERO;
        BigDecimal availableCredit = profile.getAvailableCredit() != null ? profile.getAvailableCredit() : creditLimit.subtract(usedCredit);
        BigDecimal totalAfterRequest = usedCredit.add(amount);

        CreditCheckResponse response = new CreditCheckResponse();
        response.setCreditLimit(creditLimit);
        response.setUsedCredit(usedCredit);
        response.setAvailableCredit(availableCredit);
        response.setRequestAmount(amount);

        // Check if LOCKED
        if ("LOCKED".equals(profile.getStatus())) {
            response.setAllowed(false);
            response.setReason("信用账户已锁定，无法赊销");
            response.setSuggestedLevel(null);
            return response;
        }

        // Check overdue
        List<AccountsReceivableEntity> arList = accountsReceivableRepository.findByCustomerId(customerId);
        LocalDate today = LocalDate.now();
        boolean hasOverdue = false;
        for (AccountsReceivableEntity ar : arList) {
            if (ar.getDueDate() != null
                    && ar.getDueDate().isBefore(today)
                    && ar.getBalance() != null
                    && ar.getBalance().compareTo(BigDecimal.ZERO) > 0
                    && !"PAID".equals(ar.getStatus())) {
                hasOverdue = true;
                break;
            }
        }

        // >= 100%: locked, not allowed
        if (creditLimit.compareTo(BigDecimal.ZERO) > 0
                && totalAfterRequest.compareTo(creditLimit) >= 0) {
            // Auto lock if >= 100%
            profile.setStatus("LOCKED");
            creditProfileRepository.save(profile);
            response.setAllowed(false);
            response.setReason("额度已满，无法赊销");
            response.setSuggestedLevel(null);
            return response;
        }

        // >= 80%: warning but allowed
        if (creditLimit.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal usageRatio = totalAfterRequest.multiply(new BigDecimal("100"))
                    .divide(creditLimit, 2, RoundingMode.HALF_UP);
            if (usageRatio.compareTo(new BigDecimal("80")) >= 0) {
                response.setAllowed(true);
                response.setReason("额度使用已达80%，请注意风险");
                response.setSuggestedLevel("1");
                if (hasOverdue) {
                    response.setReason(response.getReason() + "；客户存在逾期，需特殊审批");
                }
                return response;
            }
        }

        // Overdue check
        if (hasOverdue) {
            response.setAllowed(true);
            response.setReason("客户存在逾期，需特殊审批");
            response.setSuggestedLevel("2");
            return response;
        }

        // All clear
        response.setAllowed(true);
        response.setReason("信用检查通过");
        response.setSuggestedLevel("0");
        return response;
    }

    @Override
    @Transactional
    public void bossUnlock(BossUnlockRequest req) {
        String username = getCurrentUsername();

        // Verify second auth code (in production, would check against stored/configured codes)
        if (req.getSecondAuthCode() == null || req.getSecondAuthCode().isBlank()) {
            throw BusinessException.badRequest("二级授权码不能为空");
        }

        // In a real system, verify the second auth code against a secure store
        // For now, accept any non-empty code as valid (placeholder)
        if (req.getSecondAuthCode().length() < 6) {
            throw BusinessException.badRequest("二级授权码无效");
        }

        CustomerCreditProfileEntity profile = creditProfileRepository.findByCustomerId(req.getCustomerId())
                .orElseThrow(() -> BusinessException.notFound("客户信用档案", req.getCustomerId()));

        // Update profile status
        profile.setStatus("NORMAL");
        creditProfileRepository.save(profile);

        // Record the unlock
        CreditUnlockRecordEntity record = new CreditUnlockRecordEntity();
        record.setCustomerId(req.getCustomerId());
        record.setUnlockedBy(username);
        record.setUnlockReason(req.getUnlockReason());
        record.setSecondAuthCode(req.getSecondAuthCode()); // Note: in production, do NOT store raw auth codes
        record.setUnlockedAt(LocalDateTime.now());
        creditUnlockRecordRepository.save(record);

        // Audit log
        CustomerEntity customer = customerRepository.findById(req.getCustomerId())
                .orElseThrow(() -> BusinessException.notFound("客户", req.getCustomerId()));
        auditService.logCreate(username, "CREDIT_UNLOCK", profile.getId().toString(),
                String.format("老板解锁客户[%s]信用账户，原因: %s", customer.getName(), req.getUnlockReason()));
    }

    // ---- Private helpers ----

    private CustomerCreditProfileEntity createDefaultProfile(Long customerId) {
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

    private List<String> resolveApprovers(Integer approvalLevel) {
        if (approvalLevel == null || approvalLevel <= 0) {
            return List.of();
        }
        if (approvalLevel == 1) {
            return List.of("sales01");
        }
        return List.of("boss");
    }

    private String customerName(Long customerId) {
        return customerRepository.findById(customerId)
                .map(CustomerEntity::getName)
                .orElse("客户" + customerId);
    }

    private CreditApplicationResponse toApplicationResponse(SalesCreditApplicationEntity app, CustomerEntity customer) {
        CreditApplicationResponse resp = new CreditApplicationResponse();
        resp.setId(app.getId());
        resp.setOrderId(app.getOrderId());
        resp.setOrderNo(null); // populated by caller if available
        resp.setCustomerId(app.getCustomerId());
        resp.setCustomerName(customer != null ? customer.getName() : null);
        resp.setCreditAmount(app.getCreditAmount());
        resp.setCreditDays(app.getCreditDays());
        resp.setApprovedBy(app.getApprovedBy());
        resp.setApprovalLevel(app.getApprovalLevel());
        resp.setStatus(app.getStatus());
        resp.setCreatedAt(app.getCreatedAt());
        return resp;
    }

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
