package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.ApprovalFlowEntity;
import com.agrimanage.infrastructure.persistence.entity.ProductEntity;
import com.agrimanage.infrastructure.persistence.entity.ProductTaxRuleEntity;
import com.agrimanage.infrastructure.persistence.repository.ApprovalFlowRepository;
import com.agrimanage.infrastructure.persistence.repository.ProductRepository;
import com.agrimanage.infrastructure.persistence.repository.ProductTaxRuleRepository;
import com.agrimanage.interfaces.dto.TaxRuleResponse;
import com.agrimanage.interfaces.dto.TaxValidationRequest;
import com.agrimanage.interfaces.dto.TaxValidationResponse;
import com.agrimanage.interfaces.service.TaxService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * 税率服务实现
 * 关键规则:
 * - SKU自动匹配税率，不允许手动修改
 * - 税率不匹配时自动创建财务经理特批审批
 */
@Service
@RequiredArgsConstructor
@Transactional
public class TaxServiceImpl implements TaxService {

    private final ProductTaxRuleRepository productTaxRuleRepository;
    private final ProductRepository productRepository;
    private final ApprovalFlowRepository approvalFlowRepository;

    /**
     * 校验税率
     * - 对比产品配置税率与请求税率
     * - 税率由SKU自动匹配，不允许手动修改
     * - 不匹配时创建财务经理特批审批
     */
    @Override
    public TaxValidationResponse validate(TaxValidationRequest req) {
        ProductTaxRuleEntity rule = productTaxRuleRepository
                .findByProductIdAndIsActiveTrue(req.getProductId())
                .orElseThrow(() -> BusinessException.notFound("产品税率规则", req.getProductId()));

        ProductEntity product = productRepository.findById(req.getProductId())
                .orElse(null);
        String productName = product != null ? product.getName() : "未知产品";

        BigDecimal sysRate = rule.getTaxRate();
        BigDecimal reqRate = req.getTaxRate();

        TaxValidationResponse response = new TaxValidationResponse();
        response.setProductTaxRate(sysRate);
        response.setRequestedTaxRate(reqRate);

        if (reqRate == null) {
            response.setValid(true);
            response.setMessage("税率未提供，使用系统默认税率");
            return response;
        }

        // 比较税率是否一致 (scale 4)
        if (sysRate.compareTo(reqRate) == 0) {
            response.setValid(true);
            response.setMessage("税率校验通过");
        } else {
            // 税率不能手工修改，产品税率由系统自动匹配
            response.setValid(false);
            response.setMessage("税率不能手工修改，产品税率由系统自动匹配。"
                    + "系统税率: " + sysRate + "，请求税率: " + reqRate);

            // 自动创建财务经理特批审批
            createTaxRateApproval(req.getProductId(), productName, sysRate, reqRate);
        }

        return response;
    }

    /**
     * 创建税率差异审批（财务经理特批）
     */
    private void createTaxRateApproval(Long productId, String productName,
                                        BigDecimal sysRate, BigDecimal reqRate) {
        ApprovalFlowEntity flow = new ApprovalFlowEntity();
        flow.setBusinessType("TAX_RATE_APPROVAL");
        flow.setBusinessId(String.valueOf(productId));
        flow.setTitle("税率差异审批 - " + productName);
        flow.setDescription(String.format(
                "产品 %s (ID: %d) 税率与系统配置不一致。系统税率: %s, 申请税率: %s。需财务经理特批。",
                productName, productId, sysRate, reqRate));
        flow.setRequestor(getCurrentUsername());
        flow.setStatus("PENDING");
        flow.setCurrentStep(0);
        flow.setTotalSteps(1);
        flow.setCreatedAt(LocalDateTime.now());
        flow.setUpdatedAt(LocalDateTime.now());
        approvalFlowRepository.save(flow);
    }

    /**
     * 查询产品税率规则
     */
    @Override
    @Transactional(readOnly = true)
    public TaxRuleResponse getByProduct(Long productId) {
        ProductTaxRuleEntity rule = productTaxRuleRepository
                .findByProductIdAndIsActiveTrue(productId)
                .orElseThrow(() -> BusinessException.notFound("产品税率规则", productId));

        ProductEntity product = productRepository.findById(productId).orElse(null);

        TaxRuleResponse response = new TaxRuleResponse();
        response.setProductId(rule.getProductId());
        response.setProductName(product != null ? product.getName() : null);
        response.setTaxRate(rule.getTaxRate());
        response.setTaxCode(rule.getTaxCode());
        if (rule.getEffectiveFrom() != null) {
            response.setEffectiveFrom(rule.getEffectiveFrom().toLocalDate());
        }
        if (rule.getEffectiveTo() != null) {
            response.setEffectiveTo(rule.getEffectiveTo().toLocalDate());
        }
        response.setIsActive(rule.getIsActive());
        return response;
    }

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
