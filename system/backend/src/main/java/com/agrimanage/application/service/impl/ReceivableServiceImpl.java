package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.AccountsReceivableEntity;
import com.agrimanage.infrastructure.persistence.entity.CustomerCreditProfileEntity;
import com.agrimanage.infrastructure.persistence.entity.CustomerReceivableEntity;
import com.agrimanage.infrastructure.persistence.entity.NotificationEntity;
import com.agrimanage.infrastructure.persistence.repository.AccountsReceivableRepository;
import com.agrimanage.infrastructure.persistence.repository.CustomerRepository;
import com.agrimanage.infrastructure.persistence.repository.CustomerCreditProfileRepository;
import com.agrimanage.infrastructure.persistence.repository.CustomerReceivableRepository;
import com.agrimanage.infrastructure.persistence.repository.NotificationRepository;
import com.agrimanage.interfaces.dto.FreezeCreditRequest;
import com.agrimanage.interfaces.dto.ReceivableAgingResponse;
import com.agrimanage.interfaces.dto.ReceivableResponse;
import com.agrimanage.interfaces.service.ReceivableService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 应收服务实现
 * 业务规则:
 * - 到期前7天提醒
 * - 逾期1天冻结赊销
 * - 逾期15天生成催收任务
 * - 逾期30天进入法务/担保代偿流程
 * - 回款后24小时内更新应收
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ReceivableServiceImpl implements ReceivableService {

    private final AccountsReceivableRepository accountsReceivableRepository;
    private final CustomerReceivableRepository customerReceivableRepository;
    private final CustomerRepository customerRepository;
    private final CustomerCreditProfileRepository customerCreditProfileRepository;
    private final NotificationRepository notificationRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ReceivableAgingResponse> getAging() {
        List<AccountsReceivableEntity> allReceivables = accountsReceivableRepository.findAll();
        LocalDate today = LocalDate.now();

        List<ReceivableAgingResponse> agingBuckets = new ArrayList<>();
        agingBuckets.add(buildAgingBucket("0-30天", 0, 30, allReceivables, today));
        agingBuckets.add(buildAgingBucket("31-60天", 31, 60, allReceivables, today));
        agingBuckets.add(buildAgingBucket("61-90天", 61, 90, allReceivables, today));
        agingBuckets.add(buildAgingBucket("90天以上", 91, Integer.MAX_VALUE, allReceivables, today));

        return agingBuckets;
    }

    private ReceivableAgingResponse buildAgingBucket(String bucketName, int minDays, int maxDays,
                                                      List<AccountsReceivableEntity> receivables, LocalDate today) {
        List<AccountsReceivableEntity> filtered = receivables.stream()
                .filter(r -> r.getDueDate() != null)
                .filter(r -> {
                    long aging = ChronoUnit.DAYS.between(r.getDueDate(), today);
                    return aging >= minDays && aging <= maxDays;
                })
                .collect(Collectors.toList());

        ReceivableAgingResponse response = new ReceivableAgingResponse();
        response.setAgingBucket(bucketName);
        response.setCount(filtered.size());
        response.setTotalAmount(
                filtered.stream()
                        .map(r -> r.getBalance() != null ? r.getBalance() : BigDecimal.ZERO)
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
        );
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReceivableResponse> listAll() {
        List<ReceivableResponse> responses = new ArrayList<>();
        accountsReceivableRepository.findAll().forEach(ar -> responses.add(toResponse(ar)));
        customerReceivableRepository.findAll().forEach(cr -> responses.add(toResponse(cr)));
        return responses;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReceivableResponse> getByCustomer(Long customerId) {
        List<AccountsReceivableEntity> arList = accountsReceivableRepository.findByCustomerId(customerId);
        List<CustomerReceivableEntity> crList = customerReceivableRepository.findByCustomerId(customerId);

        List<ReceivableResponse> responses = new ArrayList<>();

        for (AccountsReceivableEntity ar : arList) {
            responses.add(toResponse(ar));
        }

        for (CustomerReceivableEntity cr : crList) {
            responses.add(toResponse(cr));
        }

        return responses;
    }

    private ReceivableResponse toResponse(AccountsReceivableEntity ar) {
        ReceivableResponse resp = new ReceivableResponse();
        resp.setId(ar.getId());
        resp.setCustomerId(ar.getCustomerId());
        resp.setCustomerName(findCustomerName(ar.getCustomerId()));
        resp.setOrderId(ar.getOrderId());
        resp.setTotalAmount(ar.getTotalAmount());
        resp.setPaidAmount(ar.getPaidAmount());
        resp.setBalance(ar.getBalance());
        resp.setDueDate(ar.getDueDate());
        resp.setAgingDays(ar.getAgingDays());
        resp.setStatus(ar.getStatus());
        resp.setFreezeCredit(ar.getFreezeCredit());
        return resp;
    }

    private ReceivableResponse toResponse(CustomerReceivableEntity cr) {
        ReceivableResponse resp = new ReceivableResponse();
        resp.setId(cr.getId());
        resp.setCustomerId(cr.getCustomerId());
        resp.setCustomerName(findCustomerName(cr.getCustomerId()));
        resp.setOrderId(cr.getOrderId());
        resp.setTotalAmount(cr.getAmount());
        resp.setPaidAmount(cr.getPaidAmount());
        resp.setBalance(cr.getBalance());
        resp.setDueDate(cr.getDueDate());
        resp.setStatus(cr.getStatus());
        resp.setFreezeCredit(false);
        return resp;
    }

    private String findCustomerName(Long customerId) {
        if (customerId == null) {
            return null;
        }
        return customerRepository.findById(customerId)
                .map(c -> c.getName())
                .orElse("客户#" + customerId);
    }

    /**
     * 冻结客户赊销信用
     * 业务规则: 逾期1天冻结赊销
     * - 设置所有该客户的 accounts_receivable 的 freeze_credit = true
     * - 更新 customer_credit_profile status 为 FROZEN
     */
    @Override
    public void freezeCredit(FreezeCreditRequest req) {
        LocalDate today = LocalDate.now();

        // Freeze credit on all non-PAID receivables for this customer that are overdue
        List<AccountsReceivableEntity> customerArList = accountsReceivableRepository.findByCustomerId(req.getCustomerId());
        for (AccountsReceivableEntity ar : customerArList) {
            if (ar.getDueDate() != null && ar.getDueDate().isBefore(today)
                    && !"PAID".equals(ar.getStatus())) {
                long overdueDays = ChronoUnit.DAYS.between(ar.getDueDate(), today);
                if (overdueDays >= 1) {
                    ar.setFreezeCredit(true);
                    ar.setUpdatedAt(LocalDateTime.now());
                    accountsReceivableRepository.save(ar);
                }
            }
        }

        // Update customer credit profile to FROZEN
        CustomerCreditProfileEntity profile = customerCreditProfileRepository
                .findByCustomerId(req.getCustomerId())
                .orElseThrow(() -> BusinessException.notFound("客户信用档案", req.getCustomerId()));

        profile.setStatus("FROZEN");
        profile.setUpdatedAt(LocalDateTime.now());
        customerCreditProfileRepository.save(profile);

        // Send notification
        NotificationEntity notification = new NotificationEntity();
        notification.setUserId(0L);
        notification.setTitle("信用冻结通知");
        notification.setContent("客户ID " + req.getCustomerId() + " 赊销信用已冻结。原因: " + req.getReason());
        notification.setType("CREDIT_FREEZE");
        notification.setIsRead(false);
        notification.setBusinessType("CREDIT");
        notification.setBusinessId(String.valueOf(req.getCustomerId()));
        notification.setCreatedAt(LocalDateTime.now());
        notificationRepository.save(notification);
    }

    /**
     * 生成催收任务
     * 规则:
     * - 到期前7天: 发送提醒通知
     * - 逾期 > 15天: 状态更新为 COLLECTION，生成催收通知
     * - 逾期 > 30天: 状态更新为 LEGAL，进入法务/担保代偿流程
     */
    @Override
    public void generateCollectionTask() {
        LocalDate today = LocalDate.now();

        // ========== 到期前7天提醒 ==========
        LocalDate reminderTarget = today.plusDays(7);
        List<AccountsReceivableEntity> nearingDue = accountsReceivableRepository.findAll().stream()
                .filter(r -> r.getDueDate() != null && r.getDueDate().isEqual(reminderTarget))
                .filter(r -> !"PAID".equals(r.getStatus()))
                .collect(Collectors.toList());

        for (AccountsReceivableEntity ar : nearingDue) {
            NotificationEntity reminder = new NotificationEntity();
            reminder.setUserId(0L);
            reminder.setTitle("应收到期提醒");
            reminder.setContent(String.format("应收ID %d，客户ID %d，金额 %s，将于 %s 到期，请及时跟进。",
                    ar.getId(), ar.getCustomerId(), ar.getBalance(), ar.getDueDate()));
            reminder.setType("RECEIVABLE_REMINDER");
            reminder.setIsRead(false);
            reminder.setBusinessType("RECEIVABLE");
            reminder.setBusinessId(String.valueOf(ar.getId()));
            reminder.setCreatedAt(LocalDateTime.now());
            notificationRepository.save(reminder);
        }

        // ========== 逾期15天: 生成催收任务 ==========
        List<AccountsReceivableEntity> overdue15 = accountsReceivableRepository.findAll().stream()
                .filter(r -> r.getDueDate() != null)
                .filter(r -> ChronoUnit.DAYS.between(r.getDueDate(), today) > 15)
                .filter(r -> !"PAID".equals(r.getStatus()))
                .filter(r -> !"COLLECTION".equals(r.getStatus()))
                .filter(r -> !"LEGAL".equals(r.getStatus()))
                .collect(Collectors.toList());

        for (AccountsReceivableEntity ar : overdue15) {
            ar.setStatus("COLLECTION");
            ar.setUpdatedAt(LocalDateTime.now());
            accountsReceivableRepository.save(ar);

            NotificationEntity notice = new NotificationEntity();
            notice.setUserId(0L);
            notice.setTitle("催收任务");
            notice.setContent(String.format("应收ID %d，客户ID %d，金额 %s，已逾期超15天，进入催收流程。",
                    ar.getId(), ar.getCustomerId(), ar.getBalance()));
            notice.setType("COLLECTION");
            notice.setIsRead(false);
            notice.setBusinessType("RECEIVABLE");
            notice.setBusinessId(String.valueOf(ar.getId()));
            notice.setCreatedAt(LocalDateTime.now());
            notificationRepository.save(notice);
        }

        // ========== 逾期30天: 进入法务/担保代偿流程 ==========
        List<AccountsReceivableEntity> overdue30 = accountsReceivableRepository.findAll().stream()
                .filter(r -> r.getDueDate() != null)
                .filter(r -> ChronoUnit.DAYS.between(r.getDueDate(), today) > 30)
                .filter(r -> !"PAID".equals(r.getStatus()))
                .filter(r -> !"LEGAL".equals(r.getStatus()))
                .collect(Collectors.toList());

        for (AccountsReceivableEntity ar : overdue30) {
            ar.setStatus("LEGAL");
            ar.setUpdatedAt(LocalDateTime.now());
            accountsReceivableRepository.save(ar);

            NotificationEntity notice = new NotificationEntity();
            notice.setUserId(0L);
            notice.setTitle("法务流程通知");
            notice.setContent(String.format("应收ID %d，客户ID %d，金额 %s，已逾期超30天，进入法务/担保代偿流程。",
                    ar.getId(), ar.getCustomerId(), ar.getBalance()));
            notice.setType("LEGAL");
            notice.setIsRead(false);
            notice.setBusinessType("RECEIVABLE");
            notice.setBusinessId(String.valueOf(ar.getId()));
            notice.setCreatedAt(LocalDateTime.now());
            notificationRepository.save(notice);
        }

        // ========== 同样处理 CustomerReceivable ==========
        List<CustomerReceivableEntity> crOverdue15 = customerReceivableRepository.findAll().stream()
                .filter(r -> r.getDueDate() != null)
                .filter(r -> ChronoUnit.DAYS.between(r.getDueDate(), today) > 15)
                .filter(r -> !"PAID".equals(r.getStatus()))
                .filter(r -> !"COLLECTION".equals(r.getStatus()))
                .filter(r -> !"LEGAL".equals(r.getStatus()))
                .collect(Collectors.toList());

        for (CustomerReceivableEntity cr : crOverdue15) {
            cr.setStatus("COLLECTION");
            customerReceivableRepository.save(cr);

            NotificationEntity notice = new NotificationEntity();
            notice.setUserId(0L);
            notice.setTitle("催收任务");
            notice.setContent(String.format("客户应收ID %d，客户ID %d，金额 %s，已逾期超15天，进入催收流程。",
                    cr.getId(), cr.getCustomerId(), cr.getBalance()));
            notice.setType("COLLECTION");
            notice.setIsRead(false);
            notice.setBusinessType("CUSTOMER_RECEIVABLE");
            notice.setBusinessId(String.valueOf(cr.getId()));
            notice.setCreatedAt(LocalDateTime.now());
            notificationRepository.save(notice);
        }

        List<CustomerReceivableEntity> crOverdue30 = customerReceivableRepository.findAll().stream()
                .filter(r -> r.getDueDate() != null)
                .filter(r -> ChronoUnit.DAYS.between(r.getDueDate(), today) > 30)
                .filter(r -> !"PAID".equals(r.getStatus()))
                .filter(r -> !"LEGAL".equals(r.getStatus()))
                .collect(Collectors.toList());

        for (CustomerReceivableEntity cr : crOverdue30) {
            cr.setStatus("LEGAL");
            customerReceivableRepository.save(cr);

            NotificationEntity notice = new NotificationEntity();
            notice.setUserId(0L);
            notice.setTitle("法务流程通知");
            notice.setContent(String.format("客户应收ID %d，客户ID %d，金额 %s，已逾期超30天，进入法务/担保代偿流程。",
                    cr.getId(), cr.getCustomerId(), cr.getBalance()));
            notice.setType("LEGAL");
            notice.setIsRead(false);
            notice.setBusinessType("CUSTOMER_RECEIVABLE");
            notice.setBusinessId(String.valueOf(cr.getId()));
            notice.setCreatedAt(LocalDateTime.now());
            notificationRepository.save(notice);
        }
    }
}
