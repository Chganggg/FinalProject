package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.audit.AuditService;
import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.AccountsReceivableEntity;
import com.agrimanage.infrastructure.persistence.entity.CustomerCreditProfileEntity;
import com.agrimanage.infrastructure.persistence.entity.CustomerEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryBatchEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryMovementEntity;
import com.agrimanage.infrastructure.persistence.entity.PaymentRecordEntity;
import com.agrimanage.infrastructure.persistence.entity.ProductEntity;
import com.agrimanage.infrastructure.persistence.entity.SalesOrderEntity;
import com.agrimanage.infrastructure.persistence.entity.SalesOrderItemEntity;
import com.agrimanage.infrastructure.persistence.entity.SalesPerformanceRecordEntity;
import com.agrimanage.infrastructure.persistence.entity.SalesReturnEntity;
import com.agrimanage.infrastructure.persistence.entity.SalesReturnItemEntity;
import com.agrimanage.infrastructure.persistence.repository.AccountsReceivableRepository;
import com.agrimanage.infrastructure.persistence.repository.CustomerCreditProfileRepository;
import com.agrimanage.infrastructure.persistence.repository.CustomerRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryBatchRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryMovementRepository;
import com.agrimanage.infrastructure.persistence.repository.PaymentRecordRepository;
import com.agrimanage.infrastructure.persistence.repository.ProductRepository;
import com.agrimanage.infrastructure.persistence.repository.SalesOrderItemRepository;
import com.agrimanage.infrastructure.persistence.repository.SalesOrderRepository;
import com.agrimanage.infrastructure.persistence.repository.SalesPerformanceRecordRepository;
import com.agrimanage.infrastructure.persistence.repository.SalesReturnItemRepository;
import com.agrimanage.infrastructure.persistence.repository.SalesReturnRepository;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PerformanceResponse;
import com.agrimanage.interfaces.dto.ReturnItemRequest;
import com.agrimanage.interfaces.dto.ReturnRequest;
import com.agrimanage.interfaces.dto.ReturnResponse;
import com.agrimanage.interfaces.dto.WarehouseCheckRequest;
import com.agrimanage.interfaces.service.ReturnService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReturnServiceImpl implements ReturnService {

    private final SalesReturnRepository salesReturnRepository;
    private final SalesReturnItemRepository salesReturnItemRepository;
    private final SalesOrderRepository salesOrderRepository;
    private final SalesOrderItemRepository salesOrderItemRepository;
    private final CustomerRepository customerRepository;
    private final CustomerCreditProfileRepository creditProfileRepository;
    private final ProductRepository productRepository;
    private final InventoryBatchRepository inventoryBatchRepository;
    private final InventoryMovementRepository inventoryMovementRepository;
    private final AccountsReceivableRepository accountsReceivableRepository;
    private final PaymentRecordRepository paymentRecordRepository;
    private final SalesPerformanceRecordRepository performanceRecordRepository;
    private final AuditService auditService;

    @Override
    @Transactional
    public ReturnResponse createReturn(ReturnRequest req) {
        String username = getCurrentUsername();
        LocalDateTime now = LocalDateTime.now();

        // 1. Validate order exists and is COMPLETED
        SalesOrderEntity order = salesOrderRepository.findById(req.getOrderId())
                .orElseThrow(() -> BusinessException.notFound("订单", req.getOrderId()));

        if (!"COMPLETED".equals(order.getStatus())) {
            throw BusinessException.badRequest("订单[" + order.getOrderNo() + "]状态为[" + order.getStatus()
                    + "]，仅COMPLETED状态的订单可以退货");
        }

        // 2. Check return window: default 30 days from order date
        // Quality issues: no time limit
        boolean isQualityIssue = Boolean.TRUE.equals(req.getIsQualityIssue());
        if (!isQualityIssue && order.getOrderDate() != null) {
            LocalDate orderDate = order.getOrderDate().toLocalDate();
            if (orderDate.isBefore(LocalDate.now().minusDays(30))) {
                throw BusinessException.badRequest("订单[" + order.getOrderNo() + "]已超过30天退货期限，无法退货");
            }
        }

        // 3. Freeze corresponding credit amount during return process
        CustomerEntity customer = customerRepository.findById(order.getCustomerId())
                .orElseThrow(() -> BusinessException.notFound("客户", order.getCustomerId()));

        if (Boolean.TRUE.equals(order.getIsCredit())) {
            CustomerCreditProfileEntity creditProfile = creditProfileRepository
                    .findByCustomerId(order.getCustomerId()).orElse(null);
            if (creditProfile != null) {
                // Freeze the return amount in the credit profile
                // The credit amount will be released after finance settlement
                creditProfile.setStatus("RETURN_PENDING");
                creditProfile.setUpdatedAt(now);
                creditProfileRepository.save(creditProfile);
            }
        }

        // 4. Calculate return total and create return record
        BigDecimal totalQuantity = BigDecimal.ZERO;
        BigDecimal totalAmount = BigDecimal.ZERO;
        List<SalesReturnItemEntity> returnItems = new java.util.ArrayList<>();

        for (ReturnItemRequest itemReq : req.getItems()) {
            // Validate product and batch
            ProductEntity product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> BusinessException.notFound("产品", itemReq.getProductId()));

            // Find the original order item to get the unit price
            List<SalesOrderItemEntity> orderItems = salesOrderItemRepository.findByOrderId(req.getOrderId());
            BigDecimal unitPrice = BigDecimal.ZERO;
            for (SalesOrderItemEntity oi : orderItems) {
                if (oi.getProductId().equals(itemReq.getProductId())) {
                    unitPrice = oi.getUnitPrice();
                    break;
                }
            }

            BigDecimal subtotal = unitPrice.multiply(itemReq.getQuantity()).setScale(2, RoundingMode.HALF_UP);
            totalQuantity = totalQuantity.add(itemReq.getQuantity());
            totalAmount = totalAmount.add(subtotal);

            SalesReturnItemEntity returnItem = new SalesReturnItemEntity();
            returnItem.setProductId(itemReq.getProductId());
            returnItem.setBatchId(itemReq.getBatchId());
            returnItem.setQuantity(itemReq.getQuantity());
            returnItem.setUnitPrice(unitPrice);
            returnItem.setSubtotal(subtotal);
            returnItems.add(returnItem);
        }

        // 5. Create return record
        String returnNo = "RT" + now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        SalesReturnEntity returnEntity = new SalesReturnEntity();
        returnEntity.setReturnNo(returnNo);
        returnEntity.setOrderId(req.getOrderId());
        returnEntity.setCustomerId(order.getCustomerId());
        returnEntity.setReturnReason(req.getReturnReason());
        returnEntity.setIsQualityIssue(isQualityIssue);
        returnEntity.setTotalQuantity(totalQuantity);
        returnEntity.setTotalAmount(totalAmount);
        returnEntity.setWarehouseCheckStatus("PENDING");
        returnEntity.setFinanceSettleStatus("PENDING");
        returnEntity.setStatus("PENDING");
        returnEntity.setCreatedAt(now);

        returnEntity = salesReturnRepository.save(returnEntity);

        // Save return items
        for (SalesReturnItemEntity item : returnItems) {
            item.setReturnId(returnEntity.getId());
            salesReturnItemRepository.save(item);
        }

        // Update order status
        order.setStatus("RETURNED");
        order.setUpdatedAt(now);
        salesOrderRepository.save(order);

        // Audit log
        auditService.logCreate(username, "SALES_RETURN", returnEntity.getId().toString(),
                String.format("创建退货单[%s]，订单[%s]，原因[%s]，质量问题[%s]，金额[%s]",
                        returnNo, order.getOrderNo(), req.getReturnReason(),
                        isQualityIssue ? "是" : "否", totalAmount));

        return toReturnResponse(returnEntity, customer);
    }

    @Override
    public PageResponse<ReturnResponse> list(int page, int size) {
        Page<SalesReturnEntity> pageResult = salesReturnRepository.findAll(PageRequest.of(page, size));

        List<ReturnResponse> content = pageResult.getContent().stream()
                .map(ret -> {
                    CustomerEntity customer = customerRepository.findById(ret.getCustomerId()).orElse(null);
                    return toReturnResponse(ret, customer);
                })
                .collect(Collectors.toList());

        PageResponse<ReturnResponse> response = new PageResponse<>();
        response.setContent(content);
        response.setPage(page);
        response.setSize(size);
        response.setTotalElements(pageResult.getTotalElements());
        response.setTotalPages(pageResult.getTotalPages());
        return response;
    }

    @Override
    @Transactional
    public void warehouseCheck(Long id, WarehouseCheckRequest req) {
        String username = getCurrentUsername();
        LocalDateTime now = LocalDateTime.now();

        SalesReturnEntity returnEntity = salesReturnRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("退货单", id));

        if (!"PENDING".equals(returnEntity.getWarehouseCheckStatus())) {
            throw BusinessException.badRequest("退货单仓库检查状态为[" + returnEntity.getWarehouseCheckStatus() + "]，不允许重复检查");
        }

        if (Boolean.TRUE.equals(req.getPassed())) {
            returnEntity.setWarehouseCheckStatus("PASSED");

            // Process inventory inbound for returned items
            List<SalesReturnItemEntity> items = salesReturnItemRepository.findByReturnId(id);
            for (SalesReturnItemEntity item : items) {
                if (item.getBatchId() != null) {
                    InventoryBatchEntity batch = inventoryBatchRepository.findById(item.getBatchId()).orElse(null);
                    if (batch != null) {
                        // Return items to inventory
                        batch.setQuantity(batch.getQuantity().add(item.getQuantity()));
                        batch.setAvailableQuantity(
                                (batch.getAvailableQuantity() != null ? batch.getAvailableQuantity() : BigDecimal.ZERO)
                                        .add(item.getQuantity()));
                        batch.setUpdatedAt(now);
                        inventoryBatchRepository.save(batch);
                    }
                }

                // Record inventory movement (return inbound)
                InventoryMovementEntity movement = new InventoryMovementEntity();
                movement.setBatchId(item.getBatchId());
                movement.setProductId(item.getProductId());
                movement.setMovementType("RETURN");
                movement.setQuantity(item.getQuantity());
                movement.setReferenceType("SALES_RETURN");
                movement.setReferenceId(String.valueOf(returnEntity.getId()));
                movement.setOperator(username);
                movement.setCreatedAt(now);
                inventoryMovementRepository.save(movement);
            }
        } else {
            returnEntity.setWarehouseCheckStatus("REJECTED");
            returnEntity.setStatus("REJECTED");
        }

        salesReturnRepository.save(returnEntity);

        auditService.logCreate(username, "SALES_RETURN", id.toString(),
                String.format("退货单[%s]仓库验收[%s]，备注: %s",
                        returnEntity.getReturnNo(),
                        Boolean.TRUE.equals(req.getPassed()) ? "通过" : "不通过",
                        req.getComment()));
    }

    @Override
    @Transactional
    public void financeSettle(Long id) {
        String username = getCurrentUsername();
        LocalDateTime now = LocalDateTime.now();

        SalesReturnEntity returnEntity = salesReturnRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("退货单", id));

        if (!"PASSED".equals(returnEntity.getWarehouseCheckStatus())) {
            throw BusinessException.badRequest("退货单仓库未验收通过，无法进行财务结算");
        }

        if (!"PENDING".equals(returnEntity.getFinanceSettleStatus())) {
            throw BusinessException.badRequest("退货单财务结算状态为[" + returnEntity.getFinanceSettleStatus() + "]，不允许重复结算");
        }

        SalesOrderEntity order = salesOrderRepository.findById(returnEntity.getOrderId())
                .orElseThrow(() -> BusinessException.notFound("订单", returnEntity.getOrderId()));

        // Check if this was a credit order - if so, generate red-letter offset (红字冲抵)
        if (Boolean.TRUE.equals(order.getIsCredit())) {
            List<AccountsReceivableEntity> receivables = accountsReceivableRepository
                    .findByOrderId(returnEntity.getOrderId());

            for (AccountsReceivableEntity ar : receivables) {
                if (!"PAID".equals(ar.getStatus()) && !"CANCELLED".equals(ar.getStatus())) {
                    // Red-letter offset: reduce the AR balance by the return amount
                    BigDecimal newBalance = ar.getBalance().subtract(returnEntity.getTotalAmount());
                    if (newBalance.compareTo(BigDecimal.ZERO) < 0) {
                        newBalance = BigDecimal.ZERO;
                    }
                    ar.setBalance(newBalance);
                    ar.setPaidAmount(ar.getTotalAmount().subtract(newBalance));
                    if (newBalance.compareTo(BigDecimal.ZERO) == 0) {
                        ar.setStatus("PAID");
                    }
                    ar.setUpdatedAt(now);
                    accountsReceivableRepository.save(ar);
                }
            }

            // Release frozen credit
            CustomerCreditProfileEntity creditProfile = creditProfileRepository
                    .findByCustomerId(returnEntity.getCustomerId()).orElse(null);
            if (creditProfile != null && "RETURN_PENDING".equals(creditProfile.getStatus())) {
                creditProfile.setStatus("NORMAL");
                creditProfile.setUpdatedAt(now);
                creditProfileRepository.save(creditProfile);
            }
        } else {
            // Non-credit order: generate refund payment record
            PaymentRecordEntity refund = new PaymentRecordEntity();
            refund.setPaymentNo("RF" + now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                    + UUID.randomUUID().toString().substring(0, 4));
            refund.setAmount(returnEntity.getTotalAmount());
            refund.setPaymentMethod("BANK_TRANSFER");
            refund.setPaymentDate(now);
            refund.setConfirmedBy(username);
            refund.setConfirmedAt(now);
            refund.setStatus("CONFIRMED");
            refund.setCreatedAt(now);
            paymentRecordRepository.save(refund);
        }

        returnEntity.setFinanceSettleStatus("SETTLED");
        returnEntity.setStatus("SETTLED");
        salesReturnRepository.save(returnEntity);

        auditService.logCreate(username, "SALES_RETURN", id.toString(),
                String.format("退货单[%s]财务结算完成，金额[%s]，赊销冲抵[%s]",
                        returnEntity.getReturnNo(), returnEntity.getTotalAmount(),
                        Boolean.TRUE.equals(order.getIsCredit()) ? "是(红字冲抵)" : "否(退款)"));
    }

    @Override
    @Transactional
    public void recalculatePerformance() {
        String username = getCurrentUsername();
        String period = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));

        // Get all completed/returned orders for the period
        List<SalesOrderEntity> allOrders = salesOrderRepository.findAll();

        // Group by sales person
        var groupedByPerson = allOrders.stream()
                .collect(Collectors.groupingBy(order ->
                        order.getSalesPerson() != null ? order.getSalesPerson() : "UNKNOWN"));

        for (var entry : groupedByPerson.entrySet()) {
            String salesPerson = entry.getKey();
            List<SalesOrderEntity> personOrders = entry.getValue();

            // Delete old performance records for this person/period
            List<SalesPerformanceRecordEntity> oldRecords = performanceRecordRepository
                    .findBySalesPersonAndPeriod(salesPerson, period);
            performanceRecordRepository.deleteAll(oldRecords);

            // Calculate metrics
            int orderCount = 0;
            BigDecimal totalAmount = BigDecimal.ZERO;
            BigDecimal creditAmount = BigDecimal.ZERO;
            BigDecimal returnAmount = BigDecimal.ZERO;

            for (SalesOrderEntity order : personOrders) {
                if ("CANCELLED".equals(order.getStatus())) continue;

                if ("COMPLETED".equals(order.getStatus())) {
                    orderCount++;
                    totalAmount = totalAmount.add(order.getFinalAmount() != null ? order.getFinalAmount() : BigDecimal.ZERO);
                    if (Boolean.TRUE.equals(order.getIsCredit())) {
                        creditAmount = creditAmount.add(order.getFinalAmount() != null ? order.getFinalAmount() : BigDecimal.ZERO);
                    }
                }

                if ("RETURNED".equals(order.getStatus())) {
                    // Find returns for this order
                    List<SalesReturnEntity> returns = salesReturnRepository.findByOrderId(order.getId());
                    for (SalesReturnEntity ret : returns) {
                        if ("SETTLED".equals(ret.getStatus())) {
                            returnAmount = returnAmount.add(ret.getTotalAmount() != null ? ret.getTotalAmount() : BigDecimal.ZERO);
                        }
                    }
                }
            }

            // Calculate commission (e.g., 2% of net amount after returns)
            BigDecimal netAmount = totalAmount.subtract(returnAmount);
            if (netAmount.compareTo(BigDecimal.ZERO) < 0) netAmount = BigDecimal.ZERO;
            BigDecimal commission = netAmount.multiply(new BigDecimal("0.02")).setScale(2, RoundingMode.HALF_UP);

            // Save performance record
            SalesPerformanceRecordEntity record = new SalesPerformanceRecordEntity();
            record.setSalesPerson(salesPerson);
            record.setPeriod(period);
            record.setOrderCount(orderCount);
            record.setTotalAmount(totalAmount);
            record.setCreditAmount(creditAmount);
            record.setReturnAmount(returnAmount);
            record.setCommission(commission);
            record.setCreatedAt(LocalDateTime.now());
            performanceRecordRepository.save(record);
        }

        auditService.logCreate(username, "PERFORMANCE", period,
                "重新计算销售业绩，期间: " + period);
    }

    @Override
    public List<PerformanceResponse> getPerformance() {
        String period = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        List<SalesPerformanceRecordEntity> records = performanceRecordRepository.findByPeriod(period);

        return records.stream().map(r -> {
            PerformanceResponse resp = new PerformanceResponse();
            resp.setId(r.getId());
            resp.setSalesPerson(r.getSalesPerson());
            resp.setPeriod(r.getPeriod());
            resp.setOrderCount(r.getOrderCount());
            resp.setTotalAmount(r.getTotalAmount());
            resp.setCreditAmount(r.getCreditAmount());
            resp.setReturnAmount(r.getReturnAmount());
            resp.setCommission(r.getCommission());
            return resp;
        }).collect(Collectors.toList());
    }

    // ---- Private helpers ----

    private ReturnResponse toReturnResponse(SalesReturnEntity ret, CustomerEntity customer) {
        SalesOrderEntity order = salesOrderRepository.findById(ret.getOrderId()).orElse(null);

        ReturnResponse resp = new ReturnResponse();
        resp.setId(ret.getId());
        resp.setReturnNo(ret.getReturnNo());
        resp.setOrderId(ret.getOrderId());
        resp.setOrderNo(order != null ? order.getOrderNo() : null);
        resp.setCustomerId(ret.getCustomerId());
        resp.setCustomerName(customer != null ? customer.getName() : null);
        resp.setReturnReason(ret.getReturnReason());
        resp.setIsQualityIssue(ret.getIsQualityIssue());
        resp.setTotalQuantity(ret.getTotalQuantity());
        resp.setTotalAmount(ret.getTotalAmount());
        resp.setWarehouseCheckStatus(ret.getWarehouseCheckStatus());
        resp.setFinanceSettleStatus(ret.getFinanceSettleStatus());
        resp.setStatus(ret.getStatus());
        resp.setCreatedAt(ret.getCreatedAt());
        return resp;
    }

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
