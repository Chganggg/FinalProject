package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.AccountsPayableEntity;
import com.agrimanage.infrastructure.persistence.entity.AccountsReceivableEntity;
import com.agrimanage.infrastructure.persistence.entity.AuditLogEntity;
import com.agrimanage.infrastructure.persistence.entity.CustomerEntity;
import com.agrimanage.infrastructure.persistence.entity.CustomerCreditProfileEntity;
import com.agrimanage.infrastructure.persistence.entity.PaymentRecordEntity;
import com.agrimanage.infrastructure.persistence.entity.SalesOrderEntity;
import com.agrimanage.infrastructure.persistence.repository.AccountsPayableRepository;
import com.agrimanage.infrastructure.persistence.repository.AccountsReceivableRepository;
import com.agrimanage.infrastructure.persistence.repository.AuditLogRepository;
import com.agrimanage.infrastructure.persistence.repository.CustomerRepository;
import com.agrimanage.infrastructure.persistence.repository.CustomerCreditProfileRepository;
import com.agrimanage.infrastructure.persistence.repository.PaymentRecordRepository;
import com.agrimanage.infrastructure.persistence.repository.SalesOrderRepository;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PaymentRequest;
import com.agrimanage.interfaces.dto.PaymentResponse;
import com.agrimanage.interfaces.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 支付服务实现
 * 业务规则:
 * - 回款后24小时内更新应收（代码中即时更新）
 * - 还款后若余额 <= 0 则解冻信用
 * - 双人确认机制
 */
@Service
@RequiredArgsConstructor
@Transactional
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRecordRepository paymentRecordRepository;
    private final AccountsReceivableRepository accountsReceivableRepository;
    private final AccountsPayableRepository accountsPayableRepository;
    private final CustomerCreditProfileRepository customerCreditProfileRepository;
    private final AuditLogRepository auditLogRepository;
    private final CustomerRepository customerRepository;
    private final SalesOrderRepository salesOrderRepository;

    /**
     * 创建支付
     * - 生成支付编号: "PAY" + yyyyMMddHHmmss
     * - 若提供 receivable_id: 核销应收
     *   - 更新 paid_amount, balance (= total - paid)
     *   - 若 balance <= 0: 状态更新为 PAID，解冻信用
     * - 若提供 payable_id: 核销应付
     */
    @Override
    public PaymentResponse create(PaymentRequest req) {
        if (req.getReceivableId() == null && req.getPayableId() == null) {
            throw BusinessException.badRequest("应收ID和应付ID至少提供一个");
        }
        if (req.getReceivableId() != null && req.getPayableId() != null) {
            throw BusinessException.badRequest("一次支付不能同时关联应收和应付");
        }

        String paymentNo = "PAY" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));

        PaymentRecordEntity record = new PaymentRecordEntity();
        record.setPaymentNo(paymentNo);
        record.setReceivableId(req.getReceivableId());
        record.setPayableId(req.getPayableId());
        record.setAmount(req.getAmount());
        record.setPaymentMethod(req.getPaymentMethod());
        record.setPaymentDate(LocalDateTime.now());
        record.setStatus("PENDING");
        record.setCreatedAt(LocalDateTime.now());

        // 核销应收
        if (req.getReceivableId() != null) {
            AccountsReceivableEntity ar = accountsReceivableRepository.findById(req.getReceivableId())
                    .orElseThrow(() -> BusinessException.notFound("应收记录", req.getReceivableId()));

            BigDecimal newPaid = ar.getPaidAmount() != null
                    ? ar.getPaidAmount().add(req.getAmount())
                    : req.getAmount();
            BigDecimal newBalance = ar.getTotalAmount().subtract(newPaid);

            ar.setPaidAmount(newPaid);
            ar.setBalance(newBalance);
            ar.setUpdatedAt(LocalDateTime.now());

            // 回款后24小时内更新应收（即时更新）
            if (newBalance.compareTo(BigDecimal.ZERO) <= 0) {
                ar.setStatus("PAID");
                ar.setFreezeCredit(false);

                // 解冻客户信用
                unfreezeCreditForCustomer(ar.getCustomerId());
            }
            accountsReceivableRepository.save(ar);
        }

        // 核销应付
        if (req.getPayableId() != null) {
            AccountsPayableEntity ap = accountsPayableRepository.findById(req.getPayableId())
                    .orElseThrow(() -> BusinessException.notFound("应付记录", req.getPayableId()));

            BigDecimal newPaid = ap.getPaidAmount() != null
                    ? ap.getPaidAmount().add(req.getAmount())
                    : req.getAmount();
            BigDecimal newBalance = ap.getTotalAmount().subtract(newPaid);

            ap.setPaidAmount(newPaid);
            ap.setBalance(newBalance);

            if (newBalance.compareTo(BigDecimal.ZERO) <= 0) {
                ap.setStatus("PAID");
            }
            accountsPayableRepository.save(ap);
        }

        PaymentRecordEntity saved = paymentRecordRepository.save(record);

        // Audit log
        AuditLogEntity audit = new AuditLogEntity();
        audit.setUsername(getCurrentUsername());
        audit.setAction("CREATE_PAYMENT");
        audit.setBusinessType("PAYMENT");
        audit.setBusinessId(String.valueOf(saved.getId()));
        audit.setDetail("创建支付: " + paymentNo + ", 金额: " + req.getAmount()
                + (req.getReceivableId() != null ? ", 应收ID: " + req.getReceivableId() : "")
                + (req.getPayableId() != null ? ", 应付ID: " + req.getPayableId() : ""));
        audit.setCreatedAt(LocalDateTime.now());
        auditLogRepository.save(audit);

        return toPaymentResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> list(int page, int size) {
        Page<PaymentRecordEntity> recordPage = paymentRecordRepository.findAll(PageRequest.of(page, size));
        List<PaymentResponse> content = recordPage.getContent().stream()
                .map(this::toPaymentResponse)
                .collect(Collectors.toList());

        PageResponse<PaymentResponse> response = new PageResponse<>();
        response.setContent(content);
        response.setPage(page);
        response.setSize(size);
        response.setTotalElements(recordPage.getTotalElements());
        response.setTotalPages(recordPage.getTotalPages());
        return response;
    }

    /**
     * 确认支付（第二人复核）
     * - 确认支付记录
     * - 同步更新应收/应付状态
     * - 记录审计日志
     */
    @Override
    public void confirm(Long id) {
        PaymentRecordEntity record = paymentRecordRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("支付记录", id));

        if ("CONFIRMED".equals(record.getStatus())) {
            throw BusinessException.conflict("该支付已确认，不可重复确认");
        }

        String currentUser = getCurrentUsername();

        record.setStatus("CONFIRMED");
        record.setConfirmedBy(currentUser);
        record.setConfirmedAt(LocalDateTime.now());
        paymentRecordRepository.save(record);

        // 确认后同步更新应收/应付状态
        if (record.getReceivableId() != null) {
            AccountsReceivableEntity ar = accountsReceivableRepository.findById(record.getReceivableId())
                    .orElse(null);
            if (ar != null) {
                // 回款确认后24小时内更新应收（即时更新）
                BigDecimal newPaid = ar.getPaidAmount() != null
                        ? ar.getPaidAmount().add(record.getAmount())
                        : record.getAmount();
                BigDecimal newBalance = ar.getTotalAmount().subtract(newPaid);

                ar.setPaidAmount(newPaid);
                ar.setBalance(newBalance);
                ar.setUpdatedAt(LocalDateTime.now());

                if (newBalance.compareTo(BigDecimal.ZERO) <= 0) {
                    ar.setStatus("PAID");
                    ar.setFreezeCredit(false);
                    unfreezeCreditForCustomer(ar.getCustomerId());
                }
                accountsReceivableRepository.save(ar);
            }
        }

        if (record.getPayableId() != null) {
            AccountsPayableEntity ap = accountsPayableRepository.findById(record.getPayableId())
                    .orElse(null);
            if (ap != null) {
                BigDecimal newPaid = ap.getPaidAmount() != null
                        ? ap.getPaidAmount().add(record.getAmount())
                        : record.getAmount();
                BigDecimal newBalance = ap.getTotalAmount().subtract(newPaid);

                ap.setPaidAmount(newPaid);
                ap.setBalance(newBalance);
                if (newBalance.compareTo(BigDecimal.ZERO) <= 0) {
                    ap.setStatus("PAID");
                }
                accountsPayableRepository.save(ap);
            }
        }

        // Audit log
        AuditLogEntity audit = new AuditLogEntity();
        audit.setUsername(currentUser);
        audit.setAction("CONFIRM_PAYMENT");
        audit.setBusinessType("PAYMENT");
        audit.setBusinessId(String.valueOf(id));
        audit.setDetail("确认支付: " + record.getPaymentNo() + ", 确认人: " + currentUser);
        audit.setCreatedAt(LocalDateTime.now());
        auditLogRepository.save(audit);
    }

    /**
     * 解冻客户信用
     * 当应收全部还清后，自动解冻
     */
    private void unfreezeCreditForCustomer(Long customerId) {
        if (customerId == null) return;

        // 检查该客户是否还有未结清的逾期应收
        List<AccountsReceivableEntity> customerAr = accountsReceivableRepository.findByCustomerId(customerId);
        boolean hasOverdueUnpaid = customerAr.stream()
                .anyMatch(ar -> !"PAID".equals(ar.getStatus())
                        && Boolean.TRUE.equals(ar.getFreezeCredit()));

        if (!hasOverdueUnpaid) {
            CustomerCreditProfileEntity profile = customerCreditProfileRepository
                    .findByCustomerId(customerId)
                    .orElse(null);
            if (profile != null && "FROZEN".equals(profile.getStatus())) {
                profile.setStatus("NORMAL");
                profile.setUpdatedAt(LocalDateTime.now());
                customerCreditProfileRepository.save(profile);
            }
        }
    }

    private PaymentResponse toPaymentResponse(PaymentRecordEntity record) {
        PaymentResponse resp = new PaymentResponse();
        resp.setId(record.getId());
        resp.setPaymentNo(record.getPaymentNo());
        resp.setReceivableId(record.getReceivableId());
        resp.setPayableId(record.getPayableId());
        if (record.getReceivableId() != null) {
            resp.setReceivableNo("AR" + String.format("%06d", record.getReceivableId()));
            accountsReceivableRepository.findById(record.getReceivableId()).ifPresent(ar -> {
                resp.setCustomerId(ar.getCustomerId());
                if (ar.getOrderId() != null) {
                    salesOrderRepository.findById(ar.getOrderId())
                            .map(SalesOrderEntity::getOrderNo)
                            .ifPresent(orderNo -> resp.setReceivableNo("AR-" + orderNo));
                }
                if (ar.getCustomerId() != null) {
                    customerRepository.findById(ar.getCustomerId())
                            .map(CustomerEntity::getName)
                            .ifPresent(resp::setCustomerName);
                }
            });
        }
        if (record.getPayableId() != null) {
            resp.setPayableNo("AP" + String.format("%06d", record.getPayableId()));
        }
        resp.setAmount(record.getAmount());
        resp.setPaymentMethod(record.getPaymentMethod());
        resp.setPaymentDate(record.getPaymentDate());
        resp.setConfirmedBy(record.getConfirmedBy());
        resp.setStatus(record.getStatus());
        resp.setCreatedAt(record.getCreatedAt());
        return resp;
    }

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
