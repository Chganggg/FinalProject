package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.ApprovalFlowEntity;
import com.agrimanage.infrastructure.persistence.entity.CostAdjustmentEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryBatchEntity;
import com.agrimanage.infrastructure.persistence.repository.ApprovalFlowRepository;
import com.agrimanage.infrastructure.persistence.repository.CostAdjustmentRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryBatchRepository;
import com.agrimanage.infrastructure.persistence.repository.ProductRepository;
import com.agrimanage.interfaces.dto.CostAdjustmentRequest;
import com.agrimanage.interfaces.dto.CostAdjustmentResponse;
import com.agrimanage.interfaces.dto.CostDifferenceResponse;
import com.agrimanage.interfaces.service.CostService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 成本调整服务实现
 * 关键规则:
 * - 差异 > 2% 或 差异 > 500元: 创建 COST_ADJUST 审批
 * - 差异 > 5%: 创建 财务经理 + 采购总监联签审批
 * - 生成调整编号: "CA" + yyyyMMdd + 序号
 */
@Service
@RequiredArgsConstructor
@Transactional
public class CostServiceImpl implements CostService {

    private final CostAdjustmentRepository costAdjustmentRepository;
    private final InventoryBatchRepository inventoryBatchRepository;
    private final ProductRepository productRepository;
    private final ApprovalFlowRepository approvalFlowRepository;

    /**
     * 成本调整
     * - 比较 adjusted_cost 与 original_cost
     * - 计算差异和百分比
     * - 根据差异程度触发不同级别审批
     */
    @Override
    public CostAdjustmentResponse adjust(CostAdjustmentRequest req) {
        InventoryBatchEntity batch = inventoryBatchRepository.findById(req.getBatchId())
                .orElseThrow(() -> BusinessException.notFound("库存批次", req.getBatchId()));

        BigDecimal originalCost = batch.getUnitPrice() != null ? batch.getUnitPrice() : BigDecimal.ZERO;
        BigDecimal adjustedCost = req.getAdjustedCost();

        if (originalCost.compareTo(BigDecimal.ZERO) == 0) {
            throw BusinessException.badRequest("批次原始成本为0，无法进行成本调整，请先设置初始成本");
        }

        // 计算差异
        BigDecimal difference = adjustedCost.subtract(originalCost);
        BigDecimal diffPercent = difference.abs()
                .divide(originalCost, 4, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100"));

        // 生成调整编号: "CA" + yyyyMMdd + seq
        String today = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long seq = costAdjustmentRepository.count() + 1;
        String adjustmentNo = "CA" + today + String.format("%04d", seq);

        CostAdjustmentEntity adjustment = new CostAdjustmentEntity();
        adjustment.setAdjustmentNo(adjustmentNo);
        adjustment.setBatchId(req.getBatchId());
        adjustment.setProductId(batch.getProductId());
        adjustment.setOriginalCost(originalCost);
        adjustment.setAdjustedCost(adjustedCost);
        adjustment.setDifference(difference);
        adjustment.setDifferencePercent(diffPercent);
        adjustment.setReason(req.getReason());
        adjustment.setCreatedAt(LocalDateTime.now());

        BigDecimal diffAbs = difference.abs();
        BigDecimal threshold500 = new BigDecimal("500");
        BigDecimal threshold2pct = new BigDecimal("2");
        BigDecimal threshold5pct = new BigDecimal("5");

        // 差异 > 5%: 财务经理 + 采购总监联签
        if (diffPercent.compareTo(threshold5pct) > 0) {
            adjustment.setStatus("PENDING_DUAL_APPROVAL");
            createDualApproval(batch, originalCost, adjustedCost, difference, diffPercent, req.getReason());
        }
        // 差异 > 2% 或 差异 > 500元: 创建 COST_ADJUST 审批
        else if (diffPercent.compareTo(threshold2pct) > 0
                || diffAbs.compareTo(threshold500) > 0) {
            adjustment.setStatus("PENDING_APPROVAL");
            createCostAdjustApproval(batch, originalCost, adjustedCost, difference, diffPercent, req.getReason());
        }
        // 小幅调整: 自动通过
        else {
            adjustment.setStatus("APPROVED");
            adjustment.setApprovedBy(getCurrentUsername());
            // 直接更新批次成本
            batch.setUnitPrice(adjustedCost);
            batch.setUpdatedAt(LocalDateTime.now());
            inventoryBatchRepository.save(batch);
        }

        CostAdjustmentEntity saved = costAdjustmentRepository.save(adjustment);
        return toResponse(saved, batch);
    }

    /**
     * 创建成本调整审批
     */
    private void createCostAdjustApproval(InventoryBatchEntity batch, BigDecimal originalCost,
                                           BigDecimal adjustedCost, BigDecimal difference,
                                           BigDecimal diffPercent, String reason) {
        ApprovalFlowEntity flow = new ApprovalFlowEntity();
        flow.setBusinessType("COST_ADJUST");
        flow.setBusinessId(String.valueOf(batch.getId()));
        flow.setTitle("成本调整审批 - 批次 " + batch.getBatchNo());
        flow.setDescription(String.format(
                "批次 %s (ID: %d), 产品ID: %d\n"
                        + "原始成本: %s, 调整后成本: %s\n"
                        + "差异: %s (%.2f%%)\n"
                        + "原因: %s\n"
                        + "规则: 差异 > 2%% 或 差异 > 500元，需审批。",
                batch.getBatchNo(), batch.getId(), batch.getProductId(),
                originalCost, adjustedCost, difference, diffPercent, reason));
        flow.setRequestor(getCurrentUsername());
        flow.setStatus("PENDING");
        flow.setCurrentStep(0);
        flow.setTotalSteps(1);
        flow.setCreatedAt(LocalDateTime.now());
        flow.setUpdatedAt(LocalDateTime.now());
        approvalFlowRepository.save(flow);
    }

    /**
     * 创建财务经理 + 采购总监联签审批 (> 5%)
     */
    private void createDualApproval(InventoryBatchEntity batch, BigDecimal originalCost,
                                     BigDecimal adjustedCost, BigDecimal difference,
                                     BigDecimal diffPercent, String reason) {
        ApprovalFlowEntity flow = new ApprovalFlowEntity();
        flow.setBusinessType("COST_ADJUST");
        flow.setBusinessId(String.valueOf(batch.getId()));
        flow.setTitle("成本调整联签审批 - 批次 " + batch.getBatchNo());
        flow.setDescription(String.format(
                "【联签审批】批次 %s (ID: %d), 产品ID: %d\n"
                        + "原始成本: %s, 调整后成本: %s\n"
                        + "差异: %s (%.2f%%)\n"
                        + "原因: %s\n"
                        + "规则: 差异 > 5%%，需财务经理 + 采购总监联签。",
                batch.getBatchNo(), batch.getId(), batch.getProductId(),
                originalCost, adjustedCost, difference, diffPercent, reason));
        flow.setRequestor(getCurrentUsername());
        flow.setStatus("PENDING");
        flow.setCurrentStep(0);
        flow.setTotalSteps(2); // 双人审批
        flow.setCreatedAt(LocalDateTime.now());
        flow.setUpdatedAt(LocalDateTime.now());
        approvalFlowRepository.save(flow);
    }

    /**
     * 查询成本差异
     * 返回所有当前成本与原始成本不一致的批次
     */
    @Override
    @Transactional(readOnly = true)
    public List<CostDifferenceResponse> getDifferences() {
        List<CostAdjustmentEntity> adjustments = costAdjustmentRepository.findAll();
        List<CostDifferenceResponse> differences = new ArrayList<>();

        for (CostAdjustmentEntity adj : adjustments) {
            if (adj.getDifference() != null && adj.getDifference().compareTo(BigDecimal.ZERO) != 0) {
                CostDifferenceResponse diff = new CostDifferenceResponse();
                diff.setBatchId(adj.getBatchId());
                diff.setOriginalCost(adj.getOriginalCost());
                diff.setCurrentCost(adj.getAdjustedCost());
                diff.setDifference(adj.getDifference());
                diff.setDifferencePercent(adj.getDifferencePercent());

                InventoryBatchEntity batch = inventoryBatchRepository.findById(adj.getBatchId()).orElse(null);
                if (batch != null) {
                    diff.setBatchNo(batch.getBatchNo());
                    diff.setProductId(batch.getProductId());
                    String productName = productRepository.findById(batch.getProductId())
                            .map(p -> p.getName())
                            .orElse(null);
                    diff.setProductName(productName);
                }
                differences.add(diff);
            }
        }

        return differences;
    }

    private CostAdjustmentResponse toResponse(CostAdjustmentEntity adj, InventoryBatchEntity batch) {
        CostAdjustmentResponse resp = new CostAdjustmentResponse();
        resp.setId(adj.getId());
        resp.setAdjustmentNo(adj.getAdjustmentNo());
        resp.setBatchId(adj.getBatchId());
        resp.setProductId(adj.getProductId());
        String productName = productRepository.findById(adj.getProductId())
                .map(p -> p.getName())
                .orElse(null);
        resp.setProductName(productName);
        resp.setOriginalCost(adj.getOriginalCost());
        resp.setAdjustedCost(adj.getAdjustedCost());
        resp.setDifference(adj.getDifference());
        resp.setDifferencePercent(adj.getDifferencePercent());
        resp.setReason(adj.getReason());
        resp.setApprovedBy(adj.getApprovedBy());
        resp.setStatus(adj.getStatus());
        resp.setCreatedAt(adj.getCreatedAt());
        return resp;
    }

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
