package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.audit.AuditService;
import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.CustomerCreditProfileEntity;
import com.agrimanage.infrastructure.persistence.entity.CustomerEntity;
import com.agrimanage.infrastructure.persistence.entity.CustomerPurchaseHistoryEntity;
import com.agrimanage.infrastructure.persistence.entity.ProductEntity;
import com.agrimanage.infrastructure.persistence.entity.RegionEntity;
import com.agrimanage.infrastructure.persistence.repository.CustomerCreditProfileRepository;
import com.agrimanage.infrastructure.persistence.repository.CustomerPurchaseHistoryRepository;
import com.agrimanage.infrastructure.persistence.repository.CustomerRepository;
import com.agrimanage.infrastructure.persistence.repository.ProductRepository;
import com.agrimanage.infrastructure.persistence.repository.RegionRepository;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.CreateCustomerRequest;
import com.agrimanage.interfaces.dto.CreditProfileRequest;
import com.agrimanage.interfaces.dto.CreditProfileResponse;
import com.agrimanage.interfaces.dto.CustomerPriceResponse;
import com.agrimanage.interfaces.dto.CustomerResponse;
import com.agrimanage.interfaces.dto.PurchaseHistoryResponse;
import com.agrimanage.interfaces.dto.UpdateCustomerRequest;
import com.agrimanage.interfaces.service.CustomerService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerCreditProfileRepository creditProfileRepository;
    private final CustomerPurchaseHistoryRepository purchaseHistoryRepository;
    private final ProductRepository productRepository;
    private final RegionRepository regionRepository;
    private final AuditService auditService;

    @Override
    public PageResponse<CustomerResponse> list(int page, int size) {
        Page<CustomerEntity> customerPage = customerRepository.findAll(PageRequest.of(page, size));
        List<CustomerResponse> content = customerPage.getContent().stream()
                .map(this::toCustomerResponse)
                .collect(Collectors.toList());
        PageResponse<CustomerResponse> resp = new PageResponse<>();
        resp.setContent(content);
        resp.setPage(page);
        resp.setSize(size);
        resp.setTotalElements(customerPage.getTotalElements());
        resp.setTotalPages(customerPage.getTotalPages());
        return resp;
    }

    @Override
    @Transactional
    public CustomerResponse create(CreateCustomerRequest req) {
        CustomerEntity customer = new CustomerEntity();
        customer.setName(req.getName());
        customer.setContactPerson(req.getContactPerson());
        customer.setPhone(req.getPhone());
        customer.setAddress(req.getAddress());
        customer.setRegionId(req.getRegionId());
        customer.setCustomerType(req.getCustomerType());
        customer.setIdNumber(req.getIdNumber());
        customer.setBusinessLicense(req.getBusinessLicense());
        customer.setCreatedAt(LocalDateTime.now());
        customerRepository.save(customer);

        CustomerCreditProfileEntity profile = new CustomerCreditProfileEntity();
        profile.setCustomerId(customer.getId());
        profile.setCreditLimit(BigDecimal.ZERO);
        profile.setAvailableCredit(BigDecimal.ZERO);
        profile.setUsedCredit(BigDecimal.ZERO);
        profile.setCreditDays(60);
        profile.setStatus("NORMAL");
        profile.setWarningThreshold(80);
        profile.setCreatedAt(LocalDateTime.now());
        creditProfileRepository.save(profile);

        auditService.logCreate(getCurrentUsername(), "CUSTOMER", String.valueOf(customer.getId()),
                "创建客户: " + customer.getName());

        return toCustomerResponse(customer);
    }

    @Override
    @Transactional
    public CustomerResponse update(Long id, UpdateCustomerRequest req) {
        CustomerEntity customer = customerRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("客户", id));

        if (req.getName() != null) customer.setName(req.getName());
        if (req.getContactPerson() != null) customer.setContactPerson(req.getContactPerson());
        if (req.getPhone() != null) customer.setPhone(req.getPhone());
        if (req.getAddress() != null) customer.setAddress(req.getAddress());
        if (req.getRegionId() != null) customer.setRegionId(req.getRegionId());
        customer.setUpdatedAt(LocalDateTime.now());
        customerRepository.save(customer);

        auditService.logUpdate(getCurrentUsername(), "CUSTOMER", String.valueOf(id),
                "更新客户: " + customer.getName());

        return toCustomerResponse(customer);
    }

    @Override
    public CustomerResponse getById(Long id) {
        CustomerEntity customer = customerRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("客户", id));
        return toCustomerResponse(customer);
    }

    @Override
    public CreditProfileResponse getCredit(Long id) {
        CustomerEntity customer = customerRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("客户", id));

        CustomerCreditProfileEntity profile = creditProfileRepository.findByCustomerId(id)
                .orElse(null);

        CreditProfileResponse resp = new CreditProfileResponse();
        resp.setCustomerId(id);
        resp.setCustomerName(customer.getName());
        if (profile != null) {
            resp.setCreditLimit(profile.getCreditLimit());
            resp.setAvailableCredit(profile.getAvailableCredit());
            resp.setUsedCredit(profile.getUsedCredit());
            resp.setCreditDays(profile.getCreditDays());
            resp.setStatus(profile.getStatus());
            resp.setWarningThreshold(profile.getWarningThreshold());
        }
        return resp;
    }

    @Override
    public List<PurchaseHistoryResponse> getPurchaseHistory(Long id) {
        customerRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("客户", id));

        List<CustomerPurchaseHistoryEntity> history =
                purchaseHistoryRepository.findByCustomerIdOrderByPurchaseDateDesc(id);

        return history.stream().map(h -> {
            PurchaseHistoryResponse resp = new PurchaseHistoryResponse();
            resp.setProductId(h.getProductId());
            resp.setProductName(getProductName(h.getProductId()));
            if (h.getPurchaseDate() != null) resp.setPurchaseDate(h.getPurchaseDate().toLocalDate());
            resp.setQuantity(h.getQuantity());
            resp.setUnitPrice(h.getUnitPrice());
            resp.setTotalAmount(h.getTotalAmount());
            return resp;
        }).collect(Collectors.toList());
    }

    @Override
    public List<CustomerPriceResponse> getPriceHistory(Long id) {
        customerRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("客户", id));

        List<CustomerPurchaseHistoryEntity> history =
                purchaseHistoryRepository.findTop3ByCustomerIdOrderByPurchaseDateDesc(id);

        return history.stream().map(h -> {
            CustomerPriceResponse resp = new CustomerPriceResponse();
            resp.setProductId(h.getProductId());
            resp.setProductName(getProductName(h.getProductId()));
            resp.setPrice(h.getUnitPrice());
            if (h.getPurchaseDate() != null) resp.setSaleDate(h.getPurchaseDate().toLocalDate());
            return resp;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void setCreditProfile(Long id, CreditProfileRequest req) {
        CustomerEntity customer = customerRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("客户", id));

        CustomerCreditProfileEntity profile = creditProfileRepository.findByCustomerId(id)
                .orElseGet(() -> {
                    CustomerCreditProfileEntity p = new CustomerCreditProfileEntity();
                    p.setCustomerId(id);
                    p.setCreatedAt(LocalDateTime.now());
                    return p;
                });

        if (req.getCreditLimit() != null) {
            profile.setCreditLimit(req.getCreditLimit());
            profile.setAvailableCredit(req.getCreditLimit().subtract(
                    profile.getUsedCredit() != null ? profile.getUsedCredit() : BigDecimal.ZERO));
        }
        if (req.getCreditDays() != null) profile.setCreditDays(req.getCreditDays());
        if (req.getWarningThreshold() != null) profile.setWarningThreshold(req.getWarningThreshold());
        profile.setUpdatedAt(LocalDateTime.now());
        creditProfileRepository.save(profile);

        auditService.logUpdate(getCurrentUsername(), "CUSTOMER", String.valueOf(id),
                "设置信用额度: " + req.getCreditLimit());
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

    private String getRegionName(Long regionId) {
        if (regionId == null) return null;
        return regionRepository.findById(regionId)
                .map(RegionEntity::getName)
                .orElse(null);
    }

    private CustomerResponse toCustomerResponse(CustomerEntity customer) {
        CustomerResponse resp = new CustomerResponse();
        resp.setId(customer.getId());
        resp.setName(customer.getName());
        resp.setContactPerson(customer.getContactPerson());
        resp.setPhone(customer.getPhone());
        resp.setAddress(customer.getAddress());
        resp.setRegionId(customer.getRegionId());
        resp.setRegionName(getRegionName(customer.getRegionId()));
        resp.setCustomerType(customer.getCustomerType());
        resp.setIdNumber(customer.getIdNumber());
        resp.setBusinessLicense(customer.getBusinessLicense());
        resp.setCreatedAt(customer.getCreatedAt());
        return resp;
    }
}
