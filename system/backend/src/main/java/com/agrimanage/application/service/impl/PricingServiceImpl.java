package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.audit.AuditService;
import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.CustomerEntity;
import com.agrimanage.infrastructure.persistence.entity.PriceRuleConflictEntity;
import com.agrimanage.infrastructure.persistence.entity.PriceSimulationEntity;
import com.agrimanage.infrastructure.persistence.entity.ProductEntity;
import com.agrimanage.infrastructure.persistence.entity.ProductPriceRuleEntity;
import com.agrimanage.infrastructure.persistence.entity.PromotionEntity;
import com.agrimanage.infrastructure.persistence.entity.PromotionRuleEntity;
import com.agrimanage.infrastructure.persistence.repository.CustomerRepository;
import com.agrimanage.infrastructure.persistence.repository.PriceRuleConflictRepository;
import com.agrimanage.infrastructure.persistence.repository.PriceSimulationRepository;
import com.agrimanage.infrastructure.persistence.repository.ProductPriceRuleRepository;
import com.agrimanage.infrastructure.persistence.repository.ProductRepository;
import com.agrimanage.infrastructure.persistence.repository.PromotionRepository;
import com.agrimanage.infrastructure.persistence.repository.PromotionRuleRepository;
import com.agrimanage.interfaces.dto.PriceCalculationRequest;
import com.agrimanage.interfaces.dto.PriceCalculationResponse;
import com.agrimanage.interfaces.dto.PriceConflictResponse;
import com.agrimanage.interfaces.dto.PriceSimulationRequest;
import com.agrimanage.interfaces.dto.PriceSimulationResponse;
import com.agrimanage.interfaces.service.PricingService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PricingServiceImpl implements PricingService {

    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final ProductPriceRuleRepository productPriceRuleRepository;
    private final PromotionRepository promotionRepository;
    private final PromotionRuleRepository promotionRuleRepository;
    private final PriceSimulationRepository priceSimulationRepository;
    private final PriceRuleConflictRepository priceRuleConflictRepository;
    private final AuditService auditService;

    @Override
    public PriceCalculationResponse calculate(PriceCalculationRequest req) {
        // 1. Get product base price
        ProductEntity product = productRepository.findById(req.getProductId())
                .orElseThrow(() -> BusinessException.notFound("产品", req.getProductId()));
        BigDecimal basePrice = product.getDefaultPrice() != null ? product.getDefaultPrice() : BigDecimal.ZERO;

        // 2. Get customer info for level-based discount
        String customerType = null;
        if (req.getCustomerId() != null) {
            CustomerEntity customer = customerRepository.findById(req.getCustomerId()).orElse(null);
            if (customer != null) {
                customerType = customer.getCustomerType();
            }
        }

        // 3. Apply customer level discount
        BigDecimal customerDiscount = calculateCustomerDiscount(basePrice, customerType);

        // 4. Apply quantity discount (tiered)
        BigDecimal quantityDiscount = calculateQuantityDiscount(basePrice, req.getQuantity());

        // 5. Apply payment method discount
        BigDecimal paymentDiscount = calculatePaymentDiscount(basePrice, req.getPaymentMethod());

        // 6. Apply promotion discount (with mutual exclusive check)
        BigDecimal promotionDiscount = BigDecimal.ZERO;
        List<String> warnings = new ArrayList<>();

        if (req.getPromotionId() != null) {
            PromotionEntity promotion = promotionRepository.findById(req.getPromotionId()).orElse(null);
            if (promotion != null && Boolean.TRUE.equals(promotion.getIsActive())
                    && isPromotionActive(promotion)) {
                promotionDiscount = calculatePromotionDiscount(basePrice, promotion);
                String exclusiveGroup = promotion.getMutualExclusiveGroup();

                // Check mutual exclusive group conflicts
                if (exclusiveGroup != null && !exclusiveGroup.isBlank()) {
                    List<PromotionEntity> activePromotions = promotionRepository
                            .findByIsActiveTrueAndStartDateBeforeAndEndDateAfter(LocalDate.now(), LocalDate.now());
                    for (PromotionEntity other : activePromotions) {
                        if (!other.getId().equals(promotion.getId())
                                && exclusiveGroup.equals(other.getMutualExclusiveGroup())) {
                            warnings.add("促销活动[" + promotion.getName() + "]与["
                                    + other.getName() + "]互斥组冲突，已只应用一个");
                            break;
                        }
                    }
                }
            }
        }

        // 7. Calculate final price
        BigDecimal totalDiscount = customerDiscount.add(quantityDiscount)
                .add(paymentDiscount).add(promotionDiscount);
        BigDecimal finalPrice = basePrice.subtract(totalDiscount);
        if (finalPrice.compareTo(BigDecimal.ZERO) < 0) {
            finalPrice = BigDecimal.ZERO;
        }

        PriceCalculationResponse response = new PriceCalculationResponse();
        response.setBasePrice(basePrice);
        response.setCustomerDiscount(customerDiscount);
        response.setQuantityDiscount(quantityDiscount);
        response.setPaymentDiscount(paymentDiscount);
        response.setPromotionDiscount(promotionDiscount);
        response.setFinalPrice(finalPrice);
        response.setSavingsAmount(totalDiscount);

        return response;
    }

    @Override
    @Transactional
    public PriceSimulationResponse simulate(PriceSimulationRequest req) {
        String username = getCurrentUsername();
        List<String> warnings = new ArrayList<>();

        // 1. Get product base price
        ProductEntity product = productRepository.findById(req.getProductId())
                .orElseThrow(() -> BusinessException.notFound("产品", req.getProductId()));
        BigDecimal basePrice = product.getDefaultPrice() != null ? product.getDefaultPrice() : BigDecimal.ZERO;

        // 2. Get customer info
        String customerType = null;
        if (req.getCustomerId() != null) {
            CustomerEntity customer = customerRepository.findById(req.getCustomerId()).orElse(null);
            if (customer != null) {
                customerType = customer.getCustomerType();
            }
        }

        // 3. Apply discounts
        BigDecimal customerDiscount = calculateCustomerDiscount(basePrice, customerType);
        BigDecimal quantityDiscount = calculateQuantityDiscount(basePrice, req.getQuantity());
        BigDecimal paymentDiscount = calculatePaymentDiscount(basePrice, req.getPaymentMethod());
        BigDecimal regionDiscount = BigDecimal.ZERO;

        BigDecimal promotionDiscount = BigDecimal.ZERO;

        if (req.getPromotionId() != null) {
            PromotionEntity promotion = promotionRepository.findById(req.getPromotionId()).orElse(null);
            if (promotion != null && Boolean.TRUE.equals(promotion.getIsActive())
                    && isPromotionActive(promotion)) {
                promotionDiscount = calculatePromotionDiscount(basePrice, promotion);
                String exclusiveGroup = promotion.getMutualExclusiveGroup();

                // Check mutual exclusive groups
                if (exclusiveGroup != null && !exclusiveGroup.isBlank()) {
                    List<PromotionEntity> activePromotions = promotionRepository
                            .findByIsActiveTrueAndStartDateBeforeAndEndDateAfter(LocalDate.now(), LocalDate.now());
                    for (PromotionEntity other : activePromotions) {
                        if (!other.getId().equals(promotion.getId())
                                && exclusiveGroup.equals(other.getMutualExclusiveGroup())) {
                            warnings.add("互斥组冲突: [" + promotion.getName() + "] vs [" + other.getName() + "]");
                            break;
                        }
                    }
                }
            }
        }

        // 4. Check for price rule conflicts (active rules that may block ordering)
        List<ProductPriceRuleEntity> activeRules = productPriceRuleRepository.findByProductId(req.getProductId());
        checkAndLogConflicts(req.getProductId(), activeRules, warnings);

        // 5. Calculate final price
        BigDecimal totalDiscount = customerDiscount.add(quantityDiscount)
                .add(paymentDiscount).add(regionDiscount).add(promotionDiscount);
        BigDecimal finalPrice = basePrice.subtract(totalDiscount);
        if (finalPrice.compareTo(BigDecimal.ZERO) < 0) {
            finalPrice = BigDecimal.ZERO;
        }

        // 6. Save simulation record
        PriceSimulationEntity simulation = new PriceSimulationEntity();
        simulation.setProductId(req.getProductId());
        simulation.setCustomerId(req.getCustomerId());
        simulation.setBasePrice(basePrice);
        simulation.setCustomerDiscount(customerDiscount);
        simulation.setQuantityDiscount(quantityDiscount);
        simulation.setPaymentDiscount(paymentDiscount);
        simulation.setRegionDiscount(regionDiscount);
        simulation.setPromotionDiscount(promotionDiscount);
        simulation.setFinalPrice(finalPrice);
        simulation.setCreatedAt(LocalDateTime.now());
        simulation = priceSimulationRepository.save(simulation);

        // 7. Audit log
        auditService.logCreate(username, "PRICE_SIMULATION", simulation.getId().toString(),
                String.format("产品[%s]价格模拟，最终价格: %s", product.getName(), finalPrice));

        PriceSimulationResponse response = new PriceSimulationResponse();
        response.setId(simulation.getId());
        response.setBasePrice(basePrice);
        response.setCustomerDiscount(customerDiscount);
        response.setQuantityDiscount(quantityDiscount);
        response.setPaymentDiscount(paymentDiscount);
        response.setRegionDiscount(regionDiscount);
        response.setPromotionDiscount(promotionDiscount);
        response.setFinalPrice(finalPrice);
        response.setWarnings(warnings);

        return response;
    }

    @Override
    public List<PriceConflictResponse> getConflicts() {
        List<PriceRuleConflictEntity> conflicts = priceRuleConflictRepository.findByStatus("ACTIVE");

        return conflicts.stream().map(conflict -> {
            PriceConflictResponse resp = new PriceConflictResponse();
            resp.setId(conflict.getId());
            resp.setSimulationId(conflict.getSimulationId());
            resp.setRule1Id(conflict.getRule1Id());
            resp.setRule2Id(conflict.getRule2Id());
            resp.setConflictDescription(conflict.getConflictDescription());
            resp.setStatus(conflict.getStatus());
            resp.setCreatedAt(conflict.getCreatedAt());
            return resp;
        }).collect(Collectors.toList());
    }

    // ---- Private helper methods ----

    /**
     * Calculate customer-level discount based on customer type.
     * Different customer types get different discount rates.
     */
    private BigDecimal calculateCustomerDiscount(BigDecimal basePrice, String customerType) {
        if (customerType == null) {
            return BigDecimal.ZERO;
        }

        BigDecimal discountRate;
        switch (customerType.toUpperCase()) {
            case "VIP":
                discountRate = new BigDecimal("0.05");  // 5% discount
                break;
            case "REGULAR":
                discountRate = new BigDecimal("0.02");  // 2% discount
                break;
            case "WHOLESALE":
                discountRate = new BigDecimal("0.03");  // 3% discount
                break;
            case "RETAIL":
                discountRate = BigDecimal.ZERO;          // no discount
                break;
            default:
                discountRate = BigDecimal.ZERO;
        }

        return basePrice.multiply(discountRate).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Calculate quantity-based tiered discount.
     * Tier 1: 10-50 -> 1%
     * Tier 2: 51-100 -> 2%
     * Tier 3: 101-500 -> 3%
     * Tier 4: 501-1000 -> 5%
     * Tier 5: 1000+ -> 8%
     */
    private BigDecimal calculateQuantityDiscount(BigDecimal basePrice, BigDecimal quantity) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal discountRate;
        BigDecimal ten = new BigDecimal("10");
        BigDecimal fifty = new BigDecimal("50");
        BigDecimal hundred = new BigDecimal("100");
        BigDecimal fiveHundred = new BigDecimal("500");
        BigDecimal thousand = new BigDecimal("1000");

        if (quantity.compareTo(thousand) >= 0) {
            discountRate = new BigDecimal("0.08");
        } else if (quantity.compareTo(fiveHundred) >= 0) {
            discountRate = new BigDecimal("0.05");
        } else if (quantity.compareTo(hundred) >= 0) {
            discountRate = new BigDecimal("0.03");
        } else if (quantity.compareTo(fifty) >= 0) {
            discountRate = new BigDecimal("0.02");
        } else if (quantity.compareTo(ten) >= 0) {
            discountRate = new BigDecimal("0.01");
        } else {
            discountRate = BigDecimal.ZERO;
        }

        return basePrice.multiply(discountRate).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Calculate payment method discount.
     * Cash payments get better rates; credit sales get no discount.
     */
    private BigDecimal calculatePaymentDiscount(BigDecimal basePrice, String paymentMethod) {
        if (paymentMethod == null) {
            return BigDecimal.ZERO;
        }

        BigDecimal discountRate;
        switch (paymentMethod.toUpperCase()) {
            case "CASH":
                discountRate = new BigDecimal("0.03");       // 3% for cash
                break;
            case "BANK_TRANSFER":
                discountRate = new BigDecimal("0.01");       // 1% for bank transfer
                break;
            case "WE_CHAT":
            case "ALIPAY":
                discountRate = new BigDecimal("0.005");      // 0.5% for e-payment
                break;
            case "CREDIT":
                discountRate = BigDecimal.ZERO;              // No discount for credit
                break;
            default:
                discountRate = BigDecimal.ZERO;
        }

        return basePrice.multiply(discountRate).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Calculate promotion-based discount.
     * Supports percentage-based and fixed-amount discount types.
     */
    private BigDecimal calculatePromotionDiscount(BigDecimal basePrice, PromotionEntity promotion) {
        if (promotion == null || promotion.getDiscountValue() == null) {
            return BigDecimal.ZERO;
        }

        BigDecimal discountValue = promotion.getDiscountValue();
        String discountType = promotion.getDiscountType();

        if ("PERCENTAGE".equals(discountType)) {
            return basePrice.multiply(discountValue)
                    .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        } else if ("FIXED".equals(discountType)) {
            if (discountValue.compareTo(basePrice) > 0) {
                return basePrice;
            }
            return discountValue;
        }

        return BigDecimal.ZERO;
    }

    /**
     * Check if a promotion is currently active (within date range).
     */
    private boolean isPromotionActive(PromotionEntity promotion) {
        LocalDate today = LocalDate.now();
        if (promotion.getStartDate() != null && today.isBefore(promotion.getStartDate())) {
            return false;
        }
        if (promotion.getEndDate() != null && today.isAfter(promotion.getEndDate())) {
            return false;
        }
        return true;
    }

    /**
     * Check active price rules for conflicts that would block ordering.
     * If two active rules have overlapping priority with different discount logic,
     * create a conflict record.
     */
    private void checkAndLogConflicts(Long productId, List<ProductPriceRuleEntity> rules, List<String> warnings) {
        if (rules.size() < 2) {
            return;
        }

        // Check for rules with same priority but different types
        Map<Integer, List<ProductPriceRuleEntity>> priorityMap = new HashMap<>();
        for (ProductPriceRuleEntity rule : rules) {
            if (Boolean.TRUE.equals(rule.getIsActive())) {
                priorityMap.computeIfAbsent(rule.getPriority(), k -> new ArrayList<>()).add(rule);
            }
        }

        for (Map.Entry<Integer, List<ProductPriceRuleEntity>> entry : priorityMap.entrySet()) {
            List<ProductPriceRuleEntity> samePriorityRules = entry.getValue();
            if (samePriorityRules.size() > 1) {
                for (int i = 0; i < samePriorityRules.size() - 1; i++) {
                    for (int j = i + 1; j < samePriorityRules.size(); j++) {
                        ProductPriceRuleEntity r1 = samePriorityRules.get(i);
                        ProductPriceRuleEntity r2 = samePriorityRules.get(j);

                        String conflictDesc = String.format(
                                "价格规则冲突: [%s] 与 [%s] 优先级相同(%d)，可能产生冲突",
                                r1.getRuleName(), r2.getRuleName(), entry.getKey());

                        warnings.add(conflictDesc);

                        // Check if conflict already recorded
                        List<PriceRuleConflictEntity> existing = priceRuleConflictRepository
                                .findBySimulationId(null);
                        boolean alreadyExists = existing.stream()
                                .anyMatch(c -> c.getRule1Id().equals(r1.getId())
                                        && c.getRule2Id().equals(r2.getId())
                                        && "ACTIVE".equals(c.getStatus()));

                        if (!alreadyExists) {
                            PriceRuleConflictEntity conflict = new PriceRuleConflictEntity();
                            conflict.setRule1Id(r1.getId());
                            conflict.setRule2Id(r2.getId());
                            conflict.setConflictDescription(conflictDesc);
                            conflict.setStatus("ACTIVE");
                            conflict.setCreatedAt(LocalDateTime.now());
                            priceRuleConflictRepository.save(conflict);
                        }
                    }
                }
            }
        }
    }

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
