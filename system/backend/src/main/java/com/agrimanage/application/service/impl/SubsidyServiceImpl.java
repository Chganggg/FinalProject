package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.CustomerEntity;
import com.agrimanage.infrastructure.persistence.entity.SubsidyRecordEntity;
import com.agrimanage.infrastructure.persistence.repository.CustomerRepository;
import com.agrimanage.infrastructure.persistence.repository.SubsidyRecordRepository;
import com.agrimanage.interfaces.dto.BatchSubsidyRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.SubsidyRequest;
import com.agrimanage.interfaces.dto.SubsidyResponse;
import com.agrimanage.interfaces.service.SubsidyService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 补贴服务实现
 * 关键规则:
 * - 补贴台账强校验: batch_no + invoice_no + order_no + policy_no 全部必填
 * - 批量补贴发放需要第二人数字签名
 * - 第二签名必须由不同人员完成
 */
@Service
@RequiredArgsConstructor
@Transactional
public class SubsidyServiceImpl implements SubsidyService {

    private final SubsidyRecordRepository subsidyRecordRepository;
    private final CustomerRepository customerRepository;

    /**
     * 创建补贴记录
     * 强校验: batch_no, invoice_no, order_no, policy_no 全部必填
     * 生成 record_no: "SUB" + yyyyMMdd + seq
     */
    @Override
    public SubsidyResponse create(SubsidyRequest req) {
        // 补贴台账强校验：批次 + 发票 + 销售单 + 政策号
        validateSubsidyRequest(req);

        // 生成记录编号
        String today = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long seq = subsidyRecordRepository.count() + 1;
        String recordNo = "SUB" + today + String.format("%04d", seq);

        SubsidyRecordEntity record = new SubsidyRecordEntity();
        record.setRecordNo(recordNo);
        record.setBatchNo(req.getBatchNo());
        record.setInvoiceNo(req.getInvoiceNo());
        record.setOrderNo(req.getOrderNo());
        record.setPolicyNo(req.getPolicyNo());
        record.setAmount(req.getAmount());
        record.setCustomerId(req.getCustomerId());
        record.setStatus("CREATED");
        record.setCreatedAt(LocalDateTime.now());

        SubsidyRecordEntity saved = subsidyRecordRepository.save(record);
        return toSubsidyResponse(saved);
    }

    /**
     * 强校验补贴请求字段
     */
    private void validateSubsidyRequest(SubsidyRequest req) {
        List<String> errors = new ArrayList<>();

        if (!StringUtils.hasText(req.getBatchNo())) {
            errors.add("批次号不能为空");
        }
        if (!StringUtils.hasText(req.getInvoiceNo())) {
            errors.add("发票号不能为空");
        }
        if (!StringUtils.hasText(req.getOrderNo())) {
            errors.add("销售单号不能为空");
        }
        if (!StringUtils.hasText(req.getPolicyNo())) {
            errors.add("政策号不能为空");
        }
        if (req.getAmount() == null || req.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            errors.add("补贴金额必须大于0");
        }

        if (!errors.isEmpty()) {
            throw BusinessException.badRequest("补贴台账校验失败: " + String.join("; ", errors));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<SubsidyResponse> list(int page, int size) {
        Page<SubsidyRecordEntity> recordPage = subsidyRecordRepository.findAll(PageRequest.of(page, size));

        List<SubsidyResponse> content = recordPage.getContent().stream()
                .map(this::toSubsidyResponse)
                .collect(Collectors.toList());

        PageResponse<SubsidyResponse> response = new PageResponse<>();
        response.setContent(content);
        response.setPage(page);
        response.setSize(size);
        response.setTotalElements(recordPage.getTotalElements());
        response.setTotalPages(recordPage.getTotalPages());
        return response;
    }

    /**
     * 批量补贴发放
     * 需要第二人数字签名
     * - 对每个补贴: 设置 first_sign_by = 当前用户
     * - 状态更新为 PENDING_SECOND_SIGN
     */
    @Override
    public void batchPay(BatchSubsidyRequest req) {
        if (req.getSubsidyIds() == null || req.getSubsidyIds().isEmpty()) {
            throw BusinessException.badRequest("补贴ID列表不能为空");
        }

        String currentUser = getCurrentUsername();
        List<SubsidyRecordEntity> records = new ArrayList<>();

        for (Long id : req.getSubsidyIds()) {
            SubsidyRecordEntity record = subsidyRecordRepository.findById(id)
                    .orElseThrow(() -> BusinessException.notFound("补贴记录", id));

            if (!"CREATED".equals(record.getStatus()) && !"PENDING_SECOND_SIGN".equals(record.getStatus())) {
                throw BusinessException.conflict("补贴记录 " + record.getRecordNo()
                        + " 状态为 " + record.getStatus() + "，无法进行批量发放");
            }

            // 如果已有第一签名且与当前用户相同，不允许自己给自己签第二次
            if (record.getFirstSignBy() != null && record.getFirstSignBy().equals(currentUser)) {
                throw BusinessException.badRequest("补贴记录 " + record.getRecordNo()
                        + " 第一签名人为当前用户，第二签名必须由不同人员完成");
            }

            record.setFirstSignBy(currentUser);
            record.setStatus("PENDING_SECOND_SIGN");
            records.add(record);
        }

        subsidyRecordRepository.saveAll(records);
    }

    /**
     * 第二人签批
     * 规则: 第二签名必须由不同人员完成
     * 签名完成后状态更新为 COMPLETED
     */
    @Override
    public void secondSign(Long id) {
        SubsidyRecordEntity record = subsidyRecordRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("补贴记录", id));

        if (!"PENDING_SECOND_SIGN".equals(record.getStatus())) {
            throw BusinessException.conflict("补贴记录 " + record.getRecordNo()
                    + " 状态为 " + record.getStatus() + "，无法进行第二签名。"
                    + "请先完成第一签名（批量发放）。");
        }

        String currentUser = getCurrentUsername();

        // 第一签名人和第二签名人必须不同
        if (record.getFirstSignBy() == null) {
            throw BusinessException.badRequest("补贴记录 " + record.getRecordNo()
                    + " 尚未完成第一签名，无法进行第二签名");
        }

        if (record.getFirstSignBy().equals(currentUser)) {
            throw BusinessException.badRequest("第二签名必须由不同人员完成。"
                    + "第一签名人: " + record.getFirstSignBy()
                    + "，当前用户: " + currentUser);
        }

        record.setSecondSignBy(currentUser);
        record.setStatus("COMPLETED");
        subsidyRecordRepository.save(record);
    }

    private SubsidyResponse toSubsidyResponse(SubsidyRecordEntity record) {
        String customerName = null;
        if (record.getCustomerId() != null) {
            customerName = customerRepository.findById(record.getCustomerId())
                    .map(CustomerEntity::getName)
                    .orElse(null);
        }

        SubsidyResponse resp = new SubsidyResponse();
        resp.setId(record.getId());
        resp.setRecordNo(record.getRecordNo());
        resp.setBatchNo(record.getBatchNo());
        resp.setInvoiceNo(record.getInvoiceNo());
        resp.setOrderNo(record.getOrderNo());
        resp.setPolicyNo(record.getPolicyNo());
        resp.setAmount(record.getAmount());
        resp.setCustomerId(record.getCustomerId());
        resp.setCustomerName(customerName);
        resp.setStatus(record.getStatus());
        resp.setFirstSignBy(record.getFirstSignBy());
        resp.setSecondSignBy(record.getSecondSignBy());
        resp.setCreatedAt(record.getCreatedAt());
        return resp;
    }

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
