package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.audit.AuditService;
import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.AccountsReceivableEntity;
import com.agrimanage.infrastructure.persistence.entity.CustomerCreditProfileEntity;
import com.agrimanage.infrastructure.persistence.entity.CustomerEntity;
import com.agrimanage.infrastructure.persistence.entity.CustomerPurchaseHistoryEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryBatchEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryLockEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryMovementEntity;
import com.agrimanage.infrastructure.persistence.entity.PriceRuleConflictEntity;
import com.agrimanage.infrastructure.persistence.entity.ProductEntity;
import com.agrimanage.infrastructure.persistence.entity.SalesOrderEntity;
import com.agrimanage.infrastructure.persistence.entity.SalesOrderItemEntity;
import com.agrimanage.infrastructure.persistence.repository.AccountsReceivableRepository;
import com.agrimanage.infrastructure.persistence.repository.CustomerCreditProfileRepository;
import com.agrimanage.infrastructure.persistence.repository.CustomerPurchaseHistoryRepository;
import com.agrimanage.infrastructure.persistence.repository.CustomerRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryBatchRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryLockRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryMovementRepository;
import com.agrimanage.infrastructure.persistence.repository.PriceRuleConflictRepository;
import com.agrimanage.infrastructure.persistence.repository.ProductRepository;
import com.agrimanage.infrastructure.persistence.repository.SalesOrderItemRepository;
import com.agrimanage.infrastructure.persistence.repository.SalesOrderRepository;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.CreditProfileResponse;
import com.agrimanage.interfaces.dto.CustomerPriceResponse;
import com.agrimanage.interfaces.dto.PurchaseHistoryResponse;
import com.agrimanage.interfaces.dto.CreateSalesOrderRequest;
import com.agrimanage.interfaces.dto.CustomerProfileResponse;
import com.agrimanage.interfaces.dto.SalesOrderItemRequest;
import com.agrimanage.interfaces.dto.SalesOrderItemResponse;
import com.agrimanage.interfaces.dto.SalesOrderResponse;
import com.agrimanage.interfaces.service.SalesService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SalesServiceImpl implements SalesService {

    private final CustomerRepository customerRepository;
    private final CustomerCreditProfileRepository creditProfileRepository;
    private final CustomerPurchaseHistoryRepository purchaseHistoryRepository;
    private final ProductRepository productRepository;
    private final SalesOrderRepository salesOrderRepository;
    private final SalesOrderItemRepository salesOrderItemRepository;
    private final InventoryBatchRepository inventoryBatchRepository;
    private final InventoryLockRepository inventoryLockRepository;
    private final InventoryMovementRepository inventoryMovementRepository;
    private final AccountsReceivableRepository accountsReceivableRepository;
    private final PriceRuleConflictRepository priceRuleConflictRepository;
    private final AuditService auditService;

    // ==================== CustomerEntity queries ====================

    @Override
    public PageResponse<CustomerProfileResponse> searchCustomers(int page, int size, String keyword) {
        List<CustomerEntity> allMatches;
        if (keyword != null && !keyword.isBlank()) {
            // Search by name and phone
            allMatches = customerRepository.findByNameContaining(keyword);
            // Also search by phone
            customerRepository.findByPhone(keyword).ifPresent(c -> {
                if (!allMatches.contains(c)) {
                    allMatches.add(c);
                }
            });
        } else {
            allMatches = customerRepository.findAll();
        }

        // Manual pagination
        int totalElements = allMatches.size();
        int totalPages = (int) Math.ceil((double) totalElements / size);
        int fromIndex = page * size;
        int toIndex = Math.min(fromIndex + size, totalElements);

        List<CustomerEntity> pageContent;
        if (fromIndex >= totalElements) {
            pageContent = List.of();
        } else {
            pageContent = allMatches.subList(fromIndex, toIndex);
        }

        List<CustomerProfileResponse> content = pageContent.stream()
                .map(this::toCustomerProfileSummary)
                .collect(Collectors.toList());

        PageResponse<CustomerProfileResponse> response = new PageResponse<>();
        response.setContent(content);
        response.setPage(page);
        response.setSize(size);
        response.setTotalElements(totalElements);
        response.setTotalPages(totalPages);
        return response;
    }

    @Override
    public CustomerProfileResponse getCustomerProfile(Long id) {
        CustomerEntity customer = customerRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("客户", id));

        CustomerProfileResponse resp = new CustomerProfileResponse();
        resp.setId(customer.getId());
        resp.setName(customer.getName());
        resp.setContactPerson(customer.getContactPerson());
        resp.setPhone(customer.getPhone());
        resp.setAddress(customer.getAddress());
        resp.setCustomerType(customer.getCustomerType());

        // Credit profile
        CustomerCreditProfileEntity creditProfile = creditProfileRepository.findByCustomerId(id).orElse(null);
        if (creditProfile != null) {
            CreditProfileResponse credit = new CreditProfileResponse();
            credit.setCustomerId(creditProfile.getCustomerId());
            credit.setCustomerName(customer.getName());
            credit.setCreditLimit(creditProfile.getCreditLimit());
            credit.setAvailableCredit(creditProfile.getAvailableCredit());
            credit.setUsedCredit(creditProfile.getUsedCredit());
            credit.setCreditDays(creditProfile.getCreditDays());
            credit.setStatus(creditProfile.getStatus());
            credit.setWarningThreshold(creditProfile.getWarningThreshold());
            resp.setCredit(credit);
        }

        // Recent purchases (top 3)
        resp.setRecentPurchases(getLastPurchasesDto(id));

        // Recent prices (top 3)
        resp.setRecentPrices(getLastPricesDto(id));

        return resp;
    }

    @Override
    public CreditProfileResponse getCustomerCredit(Long id) {
        CustomerEntity customer = customerRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("客户", id));

        CustomerCreditProfileEntity profile = creditProfileRepository.findByCustomerId(id)
                .orElseGet(() -> {
                    CustomerCreditProfileEntity newProfile = new CustomerCreditProfileEntity();
                    newProfile.setCustomerId(id);
                    newProfile.setCreditLimit(new BigDecimal("10000"));
                    newProfile.setAvailableCredit(new BigDecimal("10000"));
                    newProfile.setUsedCredit(BigDecimal.ZERO);
                    newProfile.setCreditDays(60);
                    newProfile.setStatus("NORMAL");
                    newProfile.setWarningThreshold(80);
                    newProfile.setCreatedAt(LocalDateTime.now());
                    newProfile.setUpdatedAt(LocalDateTime.now());
                    return creditProfileRepository.save(newProfile);
                });

        CreditProfileResponse resp = new CreditProfileResponse();
        resp.setCustomerId(profile.getCustomerId());
        resp.setCustomerName(customer.getName());
        resp.setCreditLimit(profile.getCreditLimit());
        resp.setAvailableCredit(profile.getAvailableCredit());
        resp.setUsedCredit(profile.getUsedCredit());
        resp.setCreditDays(profile.getCreditDays());
        resp.setStatus(profile.getStatus());
        resp.setWarningThreshold(profile.getWarningThreshold());
        return resp;
    }

    @Override
    public List<PurchaseHistoryResponse> getLastPurchases(Long id) {
        return getLastPurchasesDto(id);
    }

    @Override
    public List<CustomerPriceResponse> getLastPrices(Long id) {
        return getLastPricesDto(id);
    }

    // ==================== Order management ====================

    @Override
    @Transactional
    public SalesOrderResponse createOrder(CreateSalesOrderRequest req) {
        String username = getCurrentUsername();
        LocalDateTime now = LocalDateTime.now();

        // Validate customer
        CustomerEntity customer = customerRepository.findById(req.getCustomerId())
                .orElseThrow(() -> BusinessException.notFound("客户", req.getCustomerId()));

        // ===== STEP 1: Credit check =====
        boolean isCredit = Boolean.TRUE.equals(req.getIsCredit());
        if (isCredit) {
            CustomerCreditProfileEntity creditProfile = creditProfileRepository
                    .findByCustomerId(req.getCustomerId())
                    .orElseThrow(() -> BusinessException.badRequest("客户无信用档案，无法赊销"));

            if ("LOCKED".equals(creditProfile.getStatus())) {
                throw BusinessException.badRequest("客户信用账户已锁定，无法赊销");
            }

            // Check overdue
            List<AccountsReceivableEntity> arList = accountsReceivableRepository
                    .findByCustomerId(req.getCustomerId());
            LocalDate today = LocalDate.now();
            for (AccountsReceivableEntity ar : arList) {
                if (ar.getDueDate() != null
                        && ar.getDueDate().isBefore(today.minusDays(30))
                        && ar.getBalance() != null
                        && ar.getBalance().compareTo(BigDecimal.ZERO) > 0
                        && !"PAID".equals(ar.getStatus())) {
                    creditProfile.setStatus("LOCKED");
                    creditProfileRepository.save(creditProfile);
                    throw BusinessException.badRequest("客户存在逾期超过30天账款，信用账户已冻结");
                }
            }
        }

        // ===== STEP 2: Price calculation for each item =====
        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalDiscount = BigDecimal.ZERO;
        List<SalesOrderItemEntity> orderItems = new ArrayList<>();

        for (SalesOrderItemRequest itemReq : req.getItems()) {
            ProductEntity product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> BusinessException.notFound("产品", itemReq.getProductId()));

            BigDecimal basePrice = product.getDefaultPrice() != null ? product.getDefaultPrice() : BigDecimal.ZERO;
            BigDecimal quantity = itemReq.getQuantity();

            // Calculate discounts
            BigDecimal customerDiscount = calculateCustomerDiscount(basePrice, customer.getCustomerType());
            BigDecimal quantityDiscount = calculateQuantityDiscount(basePrice, quantity);
            BigDecimal paymentDiscount = calculatePaymentDiscount(basePrice, req.getPaymentMethod());

            BigDecimal itemDiscount = customerDiscount.add(quantityDiscount).add(paymentDiscount);
            BigDecimal unitPrice = basePrice.subtract(itemDiscount);
            if (unitPrice.compareTo(BigDecimal.ZERO) < 0) {
                unitPrice = BigDecimal.ZERO;
            }

            BigDecimal subtotal = unitPrice.multiply(quantity).setScale(2, RoundingMode.HALF_UP);
            totalAmount = totalAmount.add(subtotal);
            totalDiscount = totalDiscount.add(itemDiscount.multiply(quantity));

            SalesOrderItemEntity item = new SalesOrderItemEntity();
            item.setProductId(itemReq.getProductId());
            item.setQuantity(quantity);
            item.setUnitPrice(unitPrice);
            item.setSubtotal(subtotal);
            item.setCreatedAt(now);
            orderItems.add(item);
        }

        // ===== STEP 3: Price conflict check =====
        List<PriceRuleConflictEntity> conflicts = priceRuleConflictRepository.findByStatus("ACTIVE");
        if (conflicts != null && !conflicts.isEmpty()) {
            throw BusinessException.badRequest("规则冲突，需要特殊审批");
        }

        // ===== STEP 4: Inventory lock (FIFO) =====
        for (int i = 0; i < req.getItems().size(); i++) {
            SalesOrderItemRequest itemReq = req.getItems().get(i);
            SalesOrderItemEntity orderItem = orderItems.get(i);

            List<InventoryBatchEntity> batches = inventoryBatchRepository
                    .findByProductIdAndStatusOrderByProductionDateAscCreatedAtAscBatchNoAsc(
                            itemReq.getProductId(), "NORMAL");

            BigDecimal remaining = itemReq.getQuantity();
            for (InventoryBatchEntity batch : batches) {
                if (remaining.compareTo(BigDecimal.ZERO) <= 0) break;

                BigDecimal available = batch.getAvailableQuantity() != null ? batch.getAvailableQuantity() : BigDecimal.ZERO;
                BigDecimal lockQty = remaining.compareTo(available) <= 0 ? remaining : available;

                if (lockQty.compareTo(BigDecimal.ZERO) <= 0) continue;

                // Create inventory lock
                InventoryLockEntity lock = new InventoryLockEntity();
                lock.setBatchId(batch.getId());
                lock.setQuantity(lockQty);
                lock.setLockReason("销售订单锁定");
                lock.setLockType("SALES_ORDER");
                lock.setLockedBy(username);
                lock.setLockedAt(now);
                inventoryLockRepository.save(lock);

                // Update batch
                batch.setLockedQuantity(
                        (batch.getLockedQuantity() != null ? batch.getLockedQuantity() : BigDecimal.ZERO).add(lockQty));
                batch.setAvailableQuantity(available.subtract(lockQty));
                inventoryBatchRepository.save(batch);

                orderItem.setBatchId(batch.getId());
                remaining = remaining.subtract(lockQty);
            }

            if (remaining.compareTo(BigDecimal.ZERO) > 0) {
                throw BusinessException.badRequest("产品[" + itemReq.getProductId() + "]库存不足，缺少: " + remaining);
            }
        }

        // ===== STEP 5: Generate order =====
        String orderNo = "SO" + now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        SalesOrderEntity order = new SalesOrderEntity();
        order.setOrderNo(orderNo);
        order.setCustomerId(req.getCustomerId());
        order.setSalesPerson(username);
        order.setOrderDate(now);
        order.setTotalAmount(totalAmount);
        order.setDiscountAmount(totalDiscount);
        order.setFinalAmount(totalAmount.subtract(totalDiscount));
        if (order.getFinalAmount().compareTo(BigDecimal.ZERO) < 0) {
            order.setFinalAmount(BigDecimal.ZERO);
        }
        order.setPaymentMethod(req.getPaymentMethod());
        order.setIsCredit(isCredit);
        boolean smallAutoApprovedCredit = isCredit && totalAmount.compareTo(new BigDecimal("2000")) <= 0;
        order.setStatus(smallAutoApprovedCredit ? "CONFIRMED" : "PENDING");
        order.setCreatedAt(now);
        order.setUpdatedAt(now);

        order = salesOrderRepository.save(order);

        // Save order items
        for (SalesOrderItemEntity item : orderItems) {
            item.setOrderId(order.getId());
            salesOrderItemRepository.save(item);
        }

        // ===== STEP 6: Generate receivable (if credit) =====
        if (isCredit) {
            CustomerCreditProfileEntity creditProfile = creditProfileRepository
                    .findByCustomerId(req.getCustomerId())
                    .orElseThrow(() -> BusinessException.badRequest("客户无信用档案"));

            AccountsReceivableEntity receivable = new AccountsReceivableEntity();
            receivable.setCustomerId(req.getCustomerId());
            receivable.setOrderId(order.getId());
            receivable.setTotalAmount(order.getFinalAmount());
            receivable.setPaidAmount(BigDecimal.ZERO);
            receivable.setBalance(order.getFinalAmount());
            receivable.setDueDate(LocalDate.now().plusDays(
                    creditProfile.getCreditDays() != null ? creditProfile.getCreditDays() : 60));
            receivable.setAgingDays(0);
            receivable.setStatus("PENDING");
            receivable.setFreezeCredit(true);
            receivable.setCreatedAt(now);
            receivable.setUpdatedAt(now);
            accountsReceivableRepository.save(receivable);

            // Update credit profile: increase used credit, decrease available
            BigDecimal newUsed = creditProfile.getUsedCredit().add(order.getFinalAmount());
            creditProfile.setUsedCredit(newUsed);
            creditProfile.setAvailableCredit(
                    creditProfile.getCreditLimit().subtract(newUsed));
            creditProfile.setUpdatedAt(now);
            creditProfileRepository.save(creditProfile);
        }

        // ===== STEP 7: Audit log =====
        auditService.logCreate(username, "SALES_ORDER", order.getId().toString(),
                String.format("创建销售订单[%s]，客户[%s]，金额[%s]，赊销[%s]",
                        orderNo, customer.getName(), order.getFinalAmount(), isCredit ? "是" : "否"));

        return toOrderResponse(order, orderItems);
    }

    @Override
    public PageResponse<SalesOrderResponse> listOrders(int page, int size) {
        Page<SalesOrderEntity> pageResult = salesOrderRepository.findAll(PageRequest.of(page, size));

        List<SalesOrderResponse> content = pageResult.getContent().stream()
                .map(order -> {
                    List<SalesOrderItemEntity> items = salesOrderItemRepository.findByOrderId(order.getId());
                    return toOrderResponse(order, items);
                })
                .collect(Collectors.toList());

        PageResponse<SalesOrderResponse> response = new PageResponse<>();
        response.setContent(content);
        response.setPage(page);
        response.setSize(size);
        response.setTotalElements(pageResult.getTotalElements());
        response.setTotalPages(pageResult.getTotalPages());
        return response;
    }

    @Override
    public SalesOrderResponse getOrder(Long id) {
        SalesOrderEntity order = salesOrderRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("订单", id));
        List<SalesOrderItemEntity> items = salesOrderItemRepository.findByOrderId(id);
        return toOrderResponse(order, items);
    }

    @Override
    @Transactional
    public void confirmOrder(Long id) {
        String username = getCurrentUsername();
        LocalDateTime now = LocalDateTime.now();

        SalesOrderEntity order = salesOrderRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("订单", id));

        if (!"PENDING".equals(order.getStatus())) {
            throw BusinessException.badRequest("订单状态[" + order.getStatus() + "]不允许确认，仅PENDING状态可确认");
        }

        order.setStatus("CONFIRMED");
        order.setUpdatedAt(now);
        salesOrderRepository.save(order);

        // Create inventory movements (outbound) for each item
        List<SalesOrderItemEntity> items = salesOrderItemRepository.findByOrderId(id);
        for (SalesOrderItemEntity item : items) {
            InventoryMovementEntity movement = new InventoryMovementEntity();
            movement.setBatchId(item.getBatchId());
            movement.setProductId(item.getProductId());
            movement.setMovementType("OUTBOUND");
            movement.setQuantity(item.getQuantity());
            movement.setReferenceType("SALES_ORDER");
            movement.setReferenceId(String.valueOf(order.getId()));
            movement.setOperator(username);
            movement.setCreatedAt(now);
            inventoryMovementRepository.save(movement);

            // Update batch - reduce quantity and locked
            if (item.getBatchId() != null) {
                InventoryBatchEntity batch = inventoryBatchRepository.findById(item.getBatchId()).orElse(null);
                if (batch != null) {
                    BigDecimal newQty = batch.getQuantity().subtract(item.getQuantity());
                    batch.setQuantity(newQty);
                    BigDecimal newLocked = (batch.getLockedQuantity() != null ? batch.getLockedQuantity() : BigDecimal.ZERO)
                            .subtract(item.getQuantity());
                    if (newLocked.compareTo(BigDecimal.ZERO) < 0) newLocked = BigDecimal.ZERO;
                    batch.setLockedQuantity(newLocked);
                    batch.setUpdatedAt(now);
                    inventoryBatchRepository.save(batch);
                }
            }

            // Record purchase history
            CustomerPurchaseHistoryEntity history = new CustomerPurchaseHistoryEntity();
            history.setCustomerId(order.getCustomerId());
            history.setProductId(item.getProductId());
            history.setPurchaseDate(now);
            history.setQuantity(item.getQuantity());
            history.setUnitPrice(item.getUnitPrice());
            history.setTotalAmount(item.getSubtotal());
            purchaseHistoryRepository.save(history);
        }

        auditService.logCreate(username, "SALES_ORDER", id.toString(),
                String.format("确认订单[%s]，更新库存出库", order.getOrderNo()));
    }

    @Override
    @Transactional
    public void cancelOrder(Long id) {
        String username = getCurrentUsername();
        LocalDateTime now = LocalDateTime.now();

        SalesOrderEntity order = salesOrderRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("订单", id));

        if ("COMPLETED".equals(order.getStatus()) || "CANCELLED".equals(order.getStatus())) {
            throw BusinessException.badRequest("订单状态[" + order.getStatus() + "]不允许取消");
        }

        // Release inventory locks
        List<SalesOrderItemEntity> items = salesOrderItemRepository.findByOrderId(id);
        for (SalesOrderItemEntity item : items) {
            if (item.getBatchId() != null) {
                InventoryBatchEntity batch = inventoryBatchRepository.findById(item.getBatchId()).orElse(null);
                if (batch != null) {
                    // Release locked quantity back to available
                    BigDecimal newLocked = (batch.getLockedQuantity() != null ? batch.getLockedQuantity() : BigDecimal.ZERO)
                            .subtract(item.getQuantity());
                    if (newLocked.compareTo(BigDecimal.ZERO) < 0) newLocked = BigDecimal.ZERO;
                    batch.setLockedQuantity(newLocked);
                    batch.setAvailableQuantity(
                            (batch.getAvailableQuantity() != null ? batch.getAvailableQuantity() : BigDecimal.ZERO)
                                    .add(item.getQuantity()));
                    batch.setUpdatedAt(now);
                    inventoryBatchRepository.save(batch);
                }
            }
        }

        // Cancel receivable if credit
        if (Boolean.TRUE.equals(order.getIsCredit())) {
            List<AccountsReceivableEntity> receivables = accountsReceivableRepository.findByOrderId(id);
            for (AccountsReceivableEntity ar : receivables) {
                if (!"PAID".equals(ar.getStatus())) {
                    ar.setStatus("CANCELLED");
                    ar.setUpdatedAt(now);
                    accountsReceivableRepository.save(ar);
                }
            }

            // Release credit
            CustomerCreditProfileEntity creditProfile = creditProfileRepository
                    .findByCustomerId(order.getCustomerId()).orElse(null);
            if (creditProfile != null) {
                BigDecimal newUsed = creditProfile.getUsedCredit().subtract(order.getFinalAmount());
                if (newUsed.compareTo(BigDecimal.ZERO) < 0) newUsed = BigDecimal.ZERO;
                creditProfile.setUsedCredit(newUsed);
                creditProfile.setAvailableCredit(
                        creditProfile.getCreditLimit().subtract(newUsed));
                creditProfile.setUpdatedAt(now);
                creditProfileRepository.save(creditProfile);
            }
        }

        order.setStatus("CANCELLED");
        order.setUpdatedAt(now);
        salesOrderRepository.save(order);

        auditService.logCreate(username, "SALES_ORDER", id.toString(),
                String.format("取消订单[%s]，释放库存锁定", order.getOrderNo()));
    }

    @Override
    @Transactional
    public void lockInventory(Long id) {
        String username = getCurrentUsername();
        LocalDateTime now = LocalDateTime.now();

        SalesOrderEntity order = salesOrderRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("订单", id));

        List<SalesOrderItemEntity> items = salesOrderItemRepository.findByOrderId(id);
        for (SalesOrderItemEntity item : items) {
            // Find available batches using FIFO
            List<InventoryBatchEntity> batches = inventoryBatchRepository
                    .findByProductIdAndStatusOrderByProductionDateAscCreatedAtAscBatchNoAsc(
                            item.getProductId(), "NORMAL");

            BigDecimal remaining = item.getQuantity();
            for (InventoryBatchEntity batch : batches) {
                if (remaining.compareTo(BigDecimal.ZERO) <= 0) break;

                BigDecimal available = batch.getAvailableQuantity() != null ? batch.getAvailableQuantity() : BigDecimal.ZERO;
                BigDecimal lockQty = remaining.compareTo(available) <= 0 ? remaining : available;

                if (lockQty.compareTo(BigDecimal.ZERO) <= 0) continue;

                InventoryLockEntity lock = new InventoryLockEntity();
                lock.setBatchId(batch.getId());
                lock.setQuantity(lockQty);
                lock.setLockReason("销售订单[" + order.getOrderNo() + "]库存锁定");
                lock.setLockType("SALES_ORDER");
                lock.setLockedBy(username);
                lock.setLockedAt(now);
                inventoryLockRepository.save(lock);

                batch.setLockedQuantity(
                        (batch.getLockedQuantity() != null ? batch.getLockedQuantity() : BigDecimal.ZERO).add(lockQty));
                batch.setAvailableQuantity(available.subtract(lockQty));
                inventoryBatchRepository.save(batch);

                item.setBatchId(batch.getId());
                remaining = remaining.subtract(lockQty);
            }

            if (remaining.compareTo(BigDecimal.ZERO) > 0) {
                throw BusinessException.badRequest("产品[" + item.getProductId() + "]库存不足，缺少: " + remaining);
            }

            salesOrderItemRepository.save(item);
        }

        order.setStatus("PENDING");
        order.setUpdatedAt(now);
        salesOrderRepository.save(order);

        auditService.logCreate(username, "SALES_ORDER", id.toString(),
                String.format("锁定订单[%s]库存(FIFO)", order.getOrderNo()));
    }

    // ==================== Private helpers ====================

    private List<PurchaseHistoryResponse> getLastPurchasesDto(Long customerId) {
        List<CustomerPurchaseHistoryEntity> histories = purchaseHistoryRepository
                .findTop3ByCustomerIdOrderByPurchaseDateDesc(customerId);

        return histories.stream().map(h -> {
            PurchaseHistoryResponse resp = new PurchaseHistoryResponse();
            resp.setProductId(h.getProductId());
            resp.setQuantity(h.getQuantity());
            resp.setUnitPrice(h.getUnitPrice());
            resp.setTotalAmount(h.getTotalAmount());
            resp.setPurchaseDate(h.getPurchaseDate() != null ? h.getPurchaseDate().toLocalDate() : null);

            // Try to get product name
            if (h.getProductId() != null) {
                productRepository.findById(h.getProductId()).ifPresent(p -> resp.setProductName(p.getName()));
            }
            return resp;
        }).collect(Collectors.toList());
    }

    private List<CustomerPriceResponse> getLastPricesDto(Long customerId) {
        List<CustomerPurchaseHistoryEntity> histories = purchaseHistoryRepository
                .findTop3ByCustomerIdOrderByPurchaseDateDesc(customerId);

        return histories.stream().map(h -> {
            CustomerPriceResponse resp = new CustomerPriceResponse();
            resp.setProductId(h.getProductId());
            resp.setPrice(h.getUnitPrice());
            resp.setSaleDate(h.getPurchaseDate() != null ? h.getPurchaseDate().toLocalDate() : null);

            if (h.getProductId() != null) {
                productRepository.findById(h.getProductId()).ifPresent(p -> resp.setProductName(p.getName()));
            }
            return resp;
        }).collect(Collectors.toList());
    }

    private CustomerProfileResponse toCustomerProfileSummary(CustomerEntity customer) {
        CustomerProfileResponse resp = new CustomerProfileResponse();
        resp.setId(customer.getId());
        resp.setName(customer.getName());
        resp.setContactPerson(customer.getContactPerson());
        resp.setPhone(customer.getPhone());
        resp.setAddress(customer.getAddress());
        resp.setCustomerType(customer.getCustomerType());
        CustomerCreditProfileEntity creditProfile = creditProfileRepository.findByCustomerId(customer.getId()).orElse(null);
        if (creditProfile != null) {
            CreditProfileResponse credit = new CreditProfileResponse();
            credit.setCustomerId(creditProfile.getCustomerId());
            credit.setCustomerName(customer.getName());
            credit.setCreditLimit(creditProfile.getCreditLimit());
            credit.setAvailableCredit(creditProfile.getAvailableCredit());
            credit.setUsedCredit(creditProfile.getUsedCredit());
            credit.setCreditDays(creditProfile.getCreditDays());
            credit.setStatus(creditProfile.getStatus());
            credit.setWarningThreshold(creditProfile.getWarningThreshold());
            resp.setCredit(credit);
        }
        return resp;
    }

    private SalesOrderResponse toOrderResponse(SalesOrderEntity order, List<SalesOrderItemEntity> items) {
        SalesOrderResponse resp = new SalesOrderResponse();
        resp.setId(order.getId());
        resp.setOrderNo(order.getOrderNo());
        resp.setCustomerId(order.getCustomerId());

        // Get customer name
        if (order.getCustomerId() != null) {
            customerRepository.findById(order.getCustomerId())
                    .ifPresent(c -> resp.setCustomerName(c.getName()));
        }

        resp.setSalesPerson(order.getSalesPerson());
        resp.setTotalAmount(order.getTotalAmount());
        resp.setDiscountAmount(order.getDiscountAmount());
        resp.setFinalAmount(order.getFinalAmount());
        resp.setPaymentMethod(order.getPaymentMethod());
        resp.setIsCredit(order.getIsCredit());
        resp.setStatus(order.getStatus());
        resp.setCreatedAt(order.getCreatedAt());

        // Map items
        if (items != null) {
            List<SalesOrderItemResponse> itemResponses = items.stream().map(item -> {
                SalesOrderItemResponse ir = new SalesOrderItemResponse();
                ir.setId(item.getId());
                ir.setProductId(item.getProductId());
                ir.setBatchId(item.getBatchId());
                ir.setQuantity(item.getQuantity());
                ir.setUnitPrice(item.getUnitPrice());
                ir.setSubtotal(item.getSubtotal());

                // Get product name and batch no
                if (item.getProductId() != null) {
                    productRepository.findById(item.getProductId()).ifPresent(p -> ir.setProductName(p.getName()));
                }
                if (item.getBatchId() != null) {
                    inventoryBatchRepository.findById(item.getBatchId())
                            .ifPresent(b -> ir.setBatchNo(b.getBatchNo()));
                }
                return ir;
            }).collect(Collectors.toList());
            resp.setItems(itemResponses);
        }

        return resp;
    }

    // ---- Discount calculation helpers (delegated inline) ----

    private BigDecimal calculateCustomerDiscount(BigDecimal basePrice, String customerType) {
        if (customerType == null) return BigDecimal.ZERO;
        BigDecimal rate;
        switch (customerType.toUpperCase()) {
            case "VIP": rate = new BigDecimal("0.05"); break;
            case "REGULAR": rate = new BigDecimal("0.02"); break;
            case "WHOLESALE": rate = new BigDecimal("0.03"); break;
            default: rate = BigDecimal.ZERO;
        }
        return basePrice.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateQuantityDiscount(BigDecimal basePrice, BigDecimal quantity) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) return BigDecimal.ZERO;
        BigDecimal rate;
        if (quantity.compareTo(new BigDecimal("1000")) >= 0) rate = new BigDecimal("0.08");
        else if (quantity.compareTo(new BigDecimal("500")) >= 0) rate = new BigDecimal("0.05");
        else if (quantity.compareTo(new BigDecimal("100")) >= 0) rate = new BigDecimal("0.03");
        else if (quantity.compareTo(new BigDecimal("50")) >= 0) rate = new BigDecimal("0.02");
        else if (quantity.compareTo(new BigDecimal("10")) >= 0) rate = new BigDecimal("0.01");
        else rate = BigDecimal.ZERO;
        return basePrice.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculatePaymentDiscount(BigDecimal basePrice, String paymentMethod) {
        if (paymentMethod == null) return BigDecimal.ZERO;
        BigDecimal rate;
        switch (paymentMethod.toUpperCase()) {
            case "CASH": rate = new BigDecimal("0.03"); break;
            case "BANK_TRANSFER": rate = new BigDecimal("0.01"); break;
            case "WE_CHAT":
            case "ALIPAY": rate = new BigDecimal("0.005"); break;
            default: rate = BigDecimal.ZERO;
        }
        return basePrice.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }

    private String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null ? "system" : authentication.getName();
    }
}
