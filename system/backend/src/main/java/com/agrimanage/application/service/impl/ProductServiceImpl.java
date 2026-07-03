package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.audit.AuditService;
import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.CustomerPurchaseHistoryEntity;
import com.agrimanage.infrastructure.persistence.entity.ProductEntity;
import com.agrimanage.infrastructure.persistence.entity.ProductPriceRuleEntity;
import com.agrimanage.infrastructure.persistence.entity.ProductTaxRuleEntity;
import com.agrimanage.infrastructure.persistence.entity.SalesOrderItemEntity;
import com.agrimanage.infrastructure.persistence.entity.SalesOrderEntity;
import com.agrimanage.infrastructure.persistence.repository.CustomerPurchaseHistoryRepository;
import com.agrimanage.infrastructure.persistence.repository.ProductPriceRuleRepository;
import com.agrimanage.infrastructure.persistence.repository.ProductRepository;
import com.agrimanage.infrastructure.persistence.repository.ProductTaxRuleRepository;
import com.agrimanage.infrastructure.persistence.repository.SalesOrderItemRepository;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.CreateProductRequest;
import com.agrimanage.interfaces.dto.PriceHistoryResponse;
import com.agrimanage.interfaces.dto.ProductResponse;
import com.agrimanage.interfaces.dto.SafetyStockRequest;
import com.agrimanage.interfaces.dto.TaxRuleRequest;
import com.agrimanage.interfaces.dto.ToxicityRuleRequest;
import com.agrimanage.interfaces.dto.UpdateProductRequest;
import com.agrimanage.interfaces.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final ProductTaxRuleRepository productTaxRuleRepository;
    private final ProductPriceRuleRepository productPriceRuleRepository;
    private final CustomerPurchaseHistoryRepository customerPurchaseHistoryRepository;
    private final SalesOrderItemRepository salesOrderItemRepository;
    private final AuditService auditService;

    @Override
    public PageResponse<ProductResponse> list(int page, int size, String category) {
        Page<ProductEntity> productPage;
        if (category != null && !category.isBlank()) {
            List<ProductEntity> byCategory = productRepository.findByCategory(category);
            int start = page * size;
            int end = Math.min(start + size, byCategory.size());
            List<ProductEntity> paged = byCategory.subList(
                    Math.min(start, byCategory.size()), end);
            PageResponse<ProductResponse> resp = new PageResponse<>();
            resp.setContent(paged.stream().map(this::toProductResponse).collect(Collectors.toList()));
            resp.setPage(page);
            resp.setSize(size);
            resp.setTotalElements(byCategory.size());
            resp.setTotalPages((int) Math.ceil((double) byCategory.size() / size));
            return resp;
        } else {
            productPage = productRepository.findAll(PageRequest.of(page, size));
        }

        List<ProductResponse> content = productPage.getContent().stream()
                .map(this::toProductResponse)
                .collect(Collectors.toList());
        PageResponse<ProductResponse> resp = new PageResponse<>();
        resp.setContent(content);
        resp.setPage(page);
        resp.setSize(size);
        resp.setTotalElements(productPage.getTotalElements());
        resp.setTotalPages(productPage.getTotalPages());
        return resp;
    }

    @Override
    @Transactional
    public ProductResponse create(CreateProductRequest req) {
        productRepository.findByCode(req.getCode()).ifPresent(p -> {
            throw new BusinessException(409, "产品编码已存在: " + req.getCode());
        });

        ProductEntity product = new ProductEntity();
        product.setName(req.getName());
        product.setCode(req.getCode());
        product.setCategory(req.getCategory());
        product.setSpecification(req.getSpecification());
        product.setUnit(req.getUnit());
        product.setToxicityLevel(req.getToxicityLevel());
        product.setMoistureThreshold(req.getMoistureThreshold());
        product.setSafetyStock(req.getSafetyStock());
        product.setMinStock(req.getMinStock());
        product.setMaxStock(req.getMaxStock());
        product.setDefaultPrice(req.getDefaultPrice());
        product.setTaxRate(req.getTaxRate());
        product.setIsActive(true);
        product.setCreatedAt(LocalDateTime.now());
        productRepository.save(product);

        auditService.logCreate(getCurrentUsername(), "PRODUCT", String.valueOf(product.getId()),
                "创建产品: " + product.getName());

        return toProductResponse(product);
    }

    @Override
    @Transactional
    public ProductResponse update(Long id, UpdateProductRequest req) {
        ProductEntity product = productRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("产品", id));

        if (req.getName() != null) product.setName(req.getName());
        if (req.getCategory() != null) product.setCategory(req.getCategory());
        if (req.getSpecification() != null) product.setSpecification(req.getSpecification());
        if (req.getUnit() != null) product.setUnit(req.getUnit());
        if (req.getToxicityLevel() != null) product.setToxicityLevel(req.getToxicityLevel());
        if (req.getMoistureThreshold() != null) product.setMoistureThreshold(req.getMoistureThreshold());
        if (req.getSafetyStock() != null) product.setSafetyStock(req.getSafetyStock());
        if (req.getMinStock() != null) product.setMinStock(req.getMinStock());
        if (req.getMaxStock() != null) product.setMaxStock(req.getMaxStock());
        if (req.getDefaultPrice() != null) product.setDefaultPrice(req.getDefaultPrice());
        if (req.getTaxRate() != null) product.setTaxRate(req.getTaxRate());
        if (req.getIsActive() != null) product.setIsActive(req.getIsActive());
        product.setUpdatedAt(LocalDateTime.now());
        productRepository.save(product);

        auditService.logUpdate(getCurrentUsername(), "PRODUCT", String.valueOf(id),
                "更新产品: " + product.getName());

        return toProductResponse(product);
    }

    @Override
    public ProductResponse getById(Long id) {
        ProductEntity product = productRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("产品", id));
        return toProductResponse(product);
    }

    @Override
    @Transactional
    public void setTaxRule(Long productId, TaxRuleRequest req) {
        ProductEntity product = productRepository.findById(productId)
                .orElseThrow(() -> BusinessException.notFound("产品", productId));

        productTaxRuleRepository.findByProductIdAndIsActiveTrue(productId).ifPresent(rule -> {
            rule.setIsActive(false);
            productTaxRuleRepository.save(rule);
        });

        ProductTaxRuleEntity taxRule = new ProductTaxRuleEntity();
        taxRule.setProductId(productId);
        taxRule.setTaxRate(req.getTaxRate());
        taxRule.setTaxCode(req.getTaxCode());
        if (req.getEffectiveFrom() != null) taxRule.setEffectiveFrom(req.getEffectiveFrom().atStartOfDay());
        if (req.getEffectiveTo() != null) taxRule.setEffectiveTo(req.getEffectiveTo().atStartOfDay());
        taxRule.setIsActive(true);
        productTaxRuleRepository.save(taxRule);

        if (req.getTaxRate() != null) {
            product.setTaxRate(req.getTaxRate());
            productRepository.save(product);
        }

        auditService.logUpdate(getCurrentUsername(), "PRODUCT", String.valueOf(productId),
                "设置税率: " + req.getTaxRate());
    }

    @Override
    @Transactional
    public void setSafetyStock(Long productId, SafetyStockRequest req) {
        ProductEntity product = productRepository.findById(productId)
                .orElseThrow(() -> BusinessException.notFound("产品", productId));

        if (req.getSafetyStock() != null) product.setSafetyStock(req.getSafetyStock());
        if (req.getMinStock() != null) product.setMinStock(req.getMinStock());
        if (req.getMaxStock() != null) product.setMaxStock(req.getMaxStock());
        product.setUpdatedAt(LocalDateTime.now());
        productRepository.save(product);

        auditService.logUpdate(getCurrentUsername(), "PRODUCT", String.valueOf(productId),
                "设置安全库存: safety=" + req.getSafetyStock());
    }

    @Override
    @Transactional
    public void setToxicityRule(Long productId, ToxicityRuleRequest req) {
        ProductEntity product = productRepository.findById(productId)
                .orElseThrow(() -> BusinessException.notFound("产品", productId));

        product.setToxicityLevel(req.getToxicityLevel());
        product.setUpdatedAt(LocalDateTime.now());
        productRepository.save(product);

        auditService.logUpdate(getCurrentUsername(), "PRODUCT", String.valueOf(productId),
                "设置毒性等级: " + req.getToxicityLevel());
    }

    @Override
    public List<PriceHistoryResponse> getPriceHistory(Long productId) {
        ProductEntity product = productRepository.findById(productId)
                .orElseThrow(() -> BusinessException.notFound("产品", productId));

        List<PriceHistoryResponse> results = new ArrayList<>();

        List<CustomerPurchaseHistoryEntity> purchases =
                customerPurchaseHistoryRepository.findAll().stream()
                        .filter(p -> p.getProductId().equals(productId))
                        .collect(Collectors.toList());

        for (CustomerPurchaseHistoryEntity p : purchases) {
            PriceHistoryResponse r = new PriceHistoryResponse();
            r.setProductId(productId);
            r.setProductName(product.getName());
            r.setPrice(p.getUnitPrice());
            r.setCustomerName("客户" + p.getCustomerId());
            if (p.getPurchaseDate() != null) r.setSaleDate(p.getPurchaseDate());
            results.add(r);
        }

        return results;
    }

    // --- private helpers ---

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private ProductResponse toProductResponse(ProductEntity product) {
        ProductResponse resp = new ProductResponse();
        resp.setId(product.getId());
        resp.setName(product.getName());
        resp.setCode(product.getCode());
        resp.setCategory(product.getCategory());
        resp.setSpecification(product.getSpecification());
        resp.setUnit(product.getUnit());
        resp.setToxicityLevel(product.getToxicityLevel());
        resp.setMoistureThreshold(product.getMoistureThreshold());
        resp.setSafetyStock(product.getSafetyStock());
        resp.setMinStock(product.getMinStock());
        resp.setMaxStock(product.getMaxStock());
        resp.setDefaultPrice(product.getDefaultPrice());
        resp.setTaxRate(product.getTaxRate());
        resp.setIsActive(product.getIsActive());
        resp.setCreatedAt(product.getCreatedAt());
        return resp;
    }
}
