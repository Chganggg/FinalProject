package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.audit.AuditService;
import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.ProductEntity;
import com.agrimanage.infrastructure.persistence.entity.PurchaseQuoteRecordEntity;
import com.agrimanage.infrastructure.persistence.entity.SupplierEntity;
import com.agrimanage.infrastructure.persistence.entity.SupplierQualificationEntity;
import com.agrimanage.infrastructure.persistence.entity.SupplierScoreEntity;
import com.agrimanage.infrastructure.persistence.repository.ProductRepository;
import com.agrimanage.infrastructure.persistence.repository.PurchaseQuoteRecordRepository;
import com.agrimanage.infrastructure.persistence.repository.SupplierQualificationRepository;
import com.agrimanage.infrastructure.persistence.repository.SupplierRepository;
import com.agrimanage.infrastructure.persistence.repository.SupplierScoreRepository;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.CreateSupplierRequest;
import com.agrimanage.interfaces.dto.QualificationRequest;
import com.agrimanage.interfaces.dto.QualificationResponse;
import com.agrimanage.interfaces.dto.SupplierPriceResponse;
import com.agrimanage.interfaces.dto.SupplierResponse;
import com.agrimanage.interfaces.dto.SupplierScoreRequest;
import com.agrimanage.interfaces.dto.UpdateSupplierRequest;
import com.agrimanage.interfaces.service.SupplierService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SupplierServiceImpl implements SupplierService {

    private final SupplierRepository supplierRepository;
    private final SupplierQualificationRepository qualificationRepository;
    private final SupplierScoreRepository scoreRepository;
    private final PurchaseQuoteRecordRepository quoteRecordRepository;
    private final ProductRepository productRepository;
    private final AuditService auditService;

    @Override
    public PageResponse<SupplierResponse> list(int page, int size) {
        Page<SupplierEntity> supplierPage = supplierRepository.findAll(PageRequest.of(page, size));
        List<SupplierResponse> content = supplierPage.getContent().stream()
                .map(this::toSupplierResponse)
                .collect(Collectors.toList());
        PageResponse<SupplierResponse> resp = new PageResponse<>();
        resp.setContent(content);
        resp.setPage(page);
        resp.setSize(size);
        resp.setTotalElements(supplierPage.getTotalElements());
        resp.setTotalPages(supplierPage.getTotalPages());
        return resp;
    }

    @Override
    @Transactional
    public SupplierResponse create(CreateSupplierRequest req) {
        SupplierEntity supplier = new SupplierEntity();
        supplier.setName(req.getName());
        supplier.setContactPerson(req.getContactPerson());
        supplier.setPhone(req.getPhone());
        supplier.setAddress(req.getAddress());
        supplier.setSupplierType(req.getSupplierType());
        supplier.setBankAccount(req.getBankAccount());
        supplier.setBankName(req.getBankName());
        supplier.setTaxId(req.getTaxId());
        supplier.setIsActive(true);
        supplier.setCreatedAt(LocalDateTime.now());
        supplierRepository.save(supplier);

        auditService.logCreate(getCurrentUsername(), "SUPPLIER", String.valueOf(supplier.getId()),
                "创建供应商: " + supplier.getName());

        return toSupplierResponse(supplier);
    }

    @Override
    @Transactional
    public SupplierResponse update(Long id, UpdateSupplierRequest req) {
        SupplierEntity supplier = supplierRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("供应商", id));

        if (req.getName() != null) supplier.setName(req.getName());
        if (req.getContactPerson() != null) supplier.setContactPerson(req.getContactPerson());
        if (req.getPhone() != null) supplier.setPhone(req.getPhone());
        if (req.getAddress() != null) supplier.setAddress(req.getAddress());
        if (req.getIsActive() != null) supplier.setIsActive(req.getIsActive());
        supplier.setUpdatedAt(LocalDateTime.now());
        supplierRepository.save(supplier);

        auditService.logUpdate(getCurrentUsername(), "SUPPLIER", String.valueOf(id),
                "更新供应商: " + supplier.getName());

        return toSupplierResponse(supplier);
    }

    @Override
    public SupplierResponse getById(Long id) {
        SupplierEntity supplier = supplierRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("供应商", id));
        return toSupplierResponse(supplier);
    }

    @Override
    public List<QualificationResponse> getQualifications(Long id) {
        supplierRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("供应商", id));

        List<SupplierQualificationEntity> quals = qualificationRepository.findBySupplierId(id);
        return quals.stream().map(this::toQualificationResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void addQualification(Long id, QualificationRequest req) {
        supplierRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("供应商", id));

        SupplierQualificationEntity qual = new SupplierQualificationEntity();
        qual.setSupplierId(id);
        qual.setQualType(req.getQualType());
        qual.setQualNumber(req.getQualNumber());
        qual.setIssuingAuthority(req.getIssuingAuthority());
        qual.setIssueDate(req.getIssueDate());
        qual.setExpiryDate(req.getExpiryDate());
        qual.setStatus("VALID");
        qual.setCreatedAt(LocalDateTime.now());
        qualificationRepository.save(qual);

        auditService.logCreate(getCurrentUsername(), "SUPPLIER_QUAL", String.valueOf(qual.getId()),
                "添加供应商资质: " + req.getQualType());
    }

    @Override
    @Transactional
    public void addScore(Long id, SupplierScoreRequest req) {
        supplierRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("供应商", id));

        SupplierScoreEntity score = new SupplierScoreEntity();
        score.setSupplierId(id);
        score.setScore(req.getScore());
        score.setDeliveryScore(req.getDeliveryScore());
        score.setQualityScore(req.getQualityScore());
        score.setPriceScore(req.getPriceScore());
        score.setServiceScore(req.getServiceScore());
        score.setEvaluationPeriod(LocalDate.now().getYear() + "Q" + ((LocalDate.now().getMonthValue() - 1) / 3 + 1));
        score.setComment(req.getComment());
        score.setCreatedAt(LocalDateTime.now());
        scoreRepository.save(score);

        auditService.logCreate(getCurrentUsername(), "SUPPLIER_SCORE", String.valueOf(score.getId()),
                "添加供应商评分: " + req.getScore());
    }

    @Override
    public List<SupplierPriceResponse> getPriceHistory(Long id) {
        supplierRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("供应商", id));

        List<PurchaseQuoteRecordEntity> quotes = quoteRecordRepository.findAll();
        return quotes.stream()
                .filter(q -> q.getSupplierId().equals(id))
                .map(q -> {
                    SupplierPriceResponse resp = new SupplierPriceResponse();
                    resp.setProductId(q.getProductId());
                    resp.setProductName(getProductName(q.getProductId()));
                    resp.setPrice(q.getQuotedPrice());
                    resp.setQuoteDate(q.getCreatedAt() != null ? q.getCreatedAt().toLocalDate() : null);
                    return resp;
                })
                .collect(Collectors.toList());
    }

    // --- private helpers ---

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private String getProductName(Long productId) {
        if (productId == null) return null;
        return productRepository.findById(productId)
                .map(ProductEntity::getName)
                .orElse(null);
    }

    private SupplierResponse toSupplierResponse(SupplierEntity supplier) {
        SupplierResponse resp = new SupplierResponse();
        resp.setId(supplier.getId());
        resp.setName(supplier.getName());
        resp.setContactPerson(supplier.getContactPerson());
        resp.setPhone(supplier.getPhone());
        resp.setAddress(supplier.getAddress());
        resp.setSupplierType(supplier.getSupplierType());
        resp.setBankAccount(supplier.getBankAccount());
        resp.setBankName(supplier.getBankName());
        resp.setTaxId(supplier.getTaxId());
        resp.setIsActive(supplier.getIsActive());
        resp.setQualifications(qualificationRepository.findBySupplierId(supplier.getId()).stream()
                .map(this::toQualificationResponse)
                .collect(Collectors.toList()));
        resp.setCreatedAt(supplier.getCreatedAt());
        return resp;
    }

    private QualificationResponse toQualificationResponse(SupplierQualificationEntity qual) {
        QualificationResponse resp = new QualificationResponse();
        resp.setId(qual.getId());
        resp.setQualType(qual.getQualType());
        resp.setQualNumber(qual.getQualNumber());
        resp.setIssuingAuthority(qual.getIssuingAuthority());
        resp.setIssueDate(qual.getIssueDate());
        resp.setExpiryDate(qual.getExpiryDate());
        resp.setStatus(qual.getStatus());
        return resp;
    }
}
