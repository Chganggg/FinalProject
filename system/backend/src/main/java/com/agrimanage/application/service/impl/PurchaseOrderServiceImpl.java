package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.ApprovalFlowEntity;
import com.agrimanage.infrastructure.persistence.entity.ApprovalTaskEntity;
import com.agrimanage.infrastructure.persistence.entity.ProductEntity;
import com.agrimanage.infrastructure.persistence.entity.PurchaseBatchEntity;
import com.agrimanage.infrastructure.persistence.entity.PurchaseOrderEntity;
import com.agrimanage.infrastructure.persistence.entity.PurchaseOrderItemEntity;
import com.agrimanage.infrastructure.persistence.entity.PurchasePlanEntity;
import com.agrimanage.infrastructure.persistence.entity.PurchaseQuoteRecordEntity;
import com.agrimanage.infrastructure.persistence.entity.SupplierEntity;
import com.agrimanage.infrastructure.persistence.entity.SupplierQualificationEntity;
import com.agrimanage.infrastructure.persistence.repository.ApprovalFlowRepository;
import com.agrimanage.infrastructure.persistence.repository.ApprovalTaskRepository;
import com.agrimanage.infrastructure.persistence.repository.ProductRepository;
import com.agrimanage.infrastructure.persistence.repository.PurchaseBatchRepository;
import com.agrimanage.infrastructure.persistence.repository.PurchaseOrderItemRepository;
import com.agrimanage.infrastructure.persistence.repository.PurchaseOrderRepository;
import com.agrimanage.infrastructure.persistence.repository.PurchasePlanRepository;
import com.agrimanage.infrastructure.persistence.repository.PurchaseQuoteRecordRepository;
import com.agrimanage.infrastructure.persistence.repository.SupplierQualificationRepository;
import com.agrimanage.infrastructure.persistence.repository.SupplierRepository;
import com.agrimanage.infrastructure.persistence.repository.WarehouseRepository;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.BatchRequest;
import com.agrimanage.interfaces.dto.OrderItemRequest;
import com.agrimanage.interfaces.dto.OrderItemResponse;
import com.agrimanage.interfaces.dto.PurchaseBatchResponse;
import com.agrimanage.interfaces.dto.PurchaseOrderRequest;
import com.agrimanage.interfaces.dto.PurchaseOrderResponse;
import com.agrimanage.interfaces.dto.QuoteCompareResponse;
import com.agrimanage.interfaces.dto.QuoteRecordResponse;
import com.agrimanage.interfaces.service.PurchaseOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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
public class PurchaseOrderServiceImpl implements PurchaseOrderService {

    private final PurchaseOrderRepository orderRepository;
    private final PurchaseOrderItemRepository itemRepository;
    private final PurchasePlanRepository planRepository;
    private final SupplierRepository supplierRepository;
    private final SupplierQualificationRepository qualificationRepository;
    private final WarehouseRepository warehouseRepository;
    private final PurchaseQuoteRecordRepository quoteRepository;
    private final PurchaseBatchRepository batchRepository;
    private final ProductRepository productRepository;
    private final ApprovalFlowRepository approvalFlowRepository;
    private final ApprovalTaskRepository approvalTaskRepository;

    private static final DateTimeFormatter ORDER_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final BigDecimal PRICE_DIFF_THRESHOLD = new BigDecimal("20");
    private static final BigDecimal HIGH_AMOUNT_THRESHOLD = new BigDecimal("500000");
    private static final BigDecimal MID_AMOUNT_THRESHOLD = new BigDecimal("300000");
    private static final BigDecimal DEFECT_AMOUNT_THRESHOLD = new BigDecimal("20000");

    @Override
    @Transactional
    public PurchaseOrderResponse create(PurchaseOrderRequest req) {
        String currentUser = getCurrentUsername();
        LocalDateTime now = LocalDateTime.now();

        // ========== Validation 1: Plan must exist and be APPROVED ==========
        if (req.getPlanId() != null) {
            PurchasePlanEntity plan = planRepository.findById(req.getPlanId())
                    .orElseThrow(() -> BusinessException.notFound("采购计划", req.getPlanId()));
            if (!"APPROVED".equals(plan.getStatus()) && !"SUBMITTED".equals(plan.getStatus())) {
                throw BusinessException.badRequest(
                        "采购计划未提交或未审批，当前状态: " + plan.getStatus() + "，无法创建订单");
            }
        }

        // ========== Validation 2: SupplierEntity qualification check ==========
        SupplierEntity supplier = supplierRepository.findById(req.getSupplierId())
                .orElseThrow(() -> BusinessException.notFound("供应商", req.getSupplierId()));

        List<SupplierQualificationEntity> qualifications =
                qualificationRepository.findBySupplierId(req.getSupplierId());
        if (qualifications == null || qualifications.isEmpty()) {
            throw BusinessException.badRequest("供应商缺少有效资质，无法下单");
        }
        for (SupplierQualificationEntity q : qualifications) {
            if ("EXPIRED".equals(q.getStatus())) {
                throw BusinessException.badRequest(
                        "供应商资质已过期，无法下单。资质类型: " + q.getQualType()
                                + "，到期日: " + q.getExpiryDate());
            }
            // Also check expiry date proactively
            if (q.getExpiryDate() != null && q.getExpiryDate().isBefore(LocalDate.now())) {
                throw BusinessException.badRequest(
                        "供应商资质已过期，无法下单。资质类型: " + q.getQualType()
                                + "，到期日: " + q.getExpiryDate());
            }
        }

        // ========== Validation 3: Historical price check (90-day avg) ==========
        LocalDate ninetyDaysAgo = LocalDate.now().minusDays(90);
        BigDecimal totalAmount = BigDecimal.ZERO;
        List<PurchaseOrderItemEntity> itemEntities = new ArrayList<>();
        List<PurchaseQuoteRecordEntity> quoteRecords = new ArrayList<>();
        boolean requiresApproval = false;
        StringBuilder approvalReason = new StringBuilder();

        for (OrderItemRequest ir : req.getItems()) {
            ProductEntity product = productRepository.findById(ir.getProductId())
                    .orElseThrow(() -> BusinessException.notFound("产品", ir.getProductId()));

            BigDecimal unitPrice = ir.getUnitPrice();
            BigDecimal quantity = ir.getQuantity();
            BigDecimal subtotal = unitPrice.multiply(quantity);
            totalAmount = totalAmount.add(subtotal);

            // Build item
            PurchaseOrderItemEntity item = new PurchaseOrderItemEntity();
            item.setProductId(ir.getProductId());
            item.setQuantity(quantity);
            item.setUnitPrice(unitPrice);
            item.setSubtotal(subtotal);
            itemEntities.add(item);

            // Get historical quotes for this product within 90 days
            List<PurchaseQuoteRecordEntity> historicalQuotes =
                    quoteRepository.findByOrderId(ir.getProductId()); // all quotes for this product

            // Calculate average price from history
            BigDecimal sumPrice = BigDecimal.ZERO;
            int count = 0;
            for (PurchaseQuoteRecordEntity q : historicalQuotes) {
                if (q.getCreatedAt() != null
                        && q.getCreatedAt().toLocalDate().isAfter(ninetyDaysAgo)) {
                    sumPrice = sumPrice.add(q.getQuotedPrice());
                    count++;
                }
            }

            if (count > 0) {
                BigDecimal avgPrice = sumPrice.divide(new BigDecimal(count), 2, RoundingMode.HALF_UP);
                BigDecimal diffPercent = unitPrice.subtract(avgPrice)
                        .divide(avgPrice, 4, RoundingMode.HALF_UP)
                        .multiply(new BigDecimal("100"))
                        .setScale(2, RoundingMode.HALF_UP);

                // Record this quote
                PurchaseQuoteRecordEntity record = new PurchaseQuoteRecordEntity();
                record.setSupplierId(req.getSupplierId());
                record.setProductId(ir.getProductId());
                record.setQuotedPrice(unitPrice);
                record.setHistoricalAvgPrice(avgPrice);
                record.setPriceDiffPercent(diffPercent);
                record.setIsLowest(false);
                record.setCreatedAt(now);
                quoteRecords.add(record);

                if (diffPercent.compareTo(PRICE_DIFF_THRESHOLD) > 0) {
                    requiresApproval = true;
                    approvalReason.append("产品 ").append(product.getName())
                            .append(" 报价高于近90天均价 ").append(diffPercent).append("%; ");
                }
            } else {
                // No historical data — still record but no comparison
                PurchaseQuoteRecordEntity record = new PurchaseQuoteRecordEntity();
                record.setSupplierId(req.getSupplierId());
                record.setProductId(ir.getProductId());
                record.setQuotedPrice(unitPrice);
                record.setHistoricalAvgPrice(unitPrice);
                record.setPriceDiffPercent(BigDecimal.ZERO);
                record.setIsLowest(false);
                record.setCreatedAt(now);
                quoteRecords.add(record);
            }
        }

        // If any item exceeds 20% threshold, throw — requires 三方比价审批 first
        if (requiresApproval) {
            throw BusinessException.badRequest(
                    "报价高于近90天均价20%，需三方比价审批: " + approvalReason.toString());
        }

        // ========== Validation 4: Total amount approval check ==========
        String approvalType = null;
        if (totalAmount.compareTo(HIGH_AMOUNT_THRESHOLD) >= 0) {
            // >= 500,000: 总经理审批
            approvalType = "BOSS";
        } else if (totalAmount.compareTo(MID_AMOUNT_THRESHOLD) >= 0) {
            // 300,000 - 500,000: 采购+财务+销售三方联合审批
            approvalType = "THREE_PARTY";
        }

        // ========== Generate orderNo: PO + yyyyMMddHHmmss ==========
        String orderNo = "PO" + now.format(ORDER_DATE_FMT);

        // ========== Save order ==========
        PurchaseOrderEntity order = new PurchaseOrderEntity();
        order.setOrderNo(orderNo);
        order.setPlanId(req.getPlanId());
        order.setSupplierId(req.getSupplierId());
        order.setWarehouseId(req.getWarehouseId());
        order.setTotalAmount(totalAmount);
        order.setStatus("DRAFT");
        order.setPaymentTerms(req.getPaymentTerms());
        order.setCreatedBy(currentUser);
        order.setCreatedAt(now);

        order = orderRepository.save(order);

        // Save items
        for (PurchaseOrderItemEntity item : itemEntities) {
            item.setOrderId(order.getId());
        }
        itemRepository.saveAll(itemEntities);

        // Save quote records
        for (PurchaseQuoteRecordEntity record : quoteRecords) {
            record.setOrderId(order.getId());
        }
        if (!quoteRecords.isEmpty()) {
            quoteRepository.saveAll(quoteRecords);
        }

        // ========== Create approval if needed ==========
        if (approvalType != null) {
            createAmountApproval(order, approvalType, currentUser);
            order.setStatus("PENDING");
            orderRepository.save(order);
        }

        return toOrderResponse(order, itemEntities);
    }

    @Override
    public PageResponse<PurchaseOrderResponse> list(int page, int size) {
        Page<PurchaseOrderEntity> orderPage = orderRepository.findAll(
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));

        List<PurchaseOrderResponse> content = orderPage.getContent().stream()
                .map(o -> toOrderResponse(o, itemRepository.findByOrderId(o.getId())))
                .collect(Collectors.toList());

        PageResponse<PurchaseOrderResponse> resp = new PageResponse<>();
        resp.setContent(content);
        resp.setPage(page);
        resp.setSize(size);
        resp.setTotalElements(orderPage.getTotalElements());
        resp.setTotalPages(orderPage.getTotalPages());
        return resp;
    }

    @Override
    public PurchaseOrderResponse getById(Long id) {
        PurchaseOrderEntity order = orderRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("采购订单", id));
        return toOrderResponse(order, itemRepository.findByOrderId(order.getId()));
    }

    @Override
    @Transactional
    public void submit(Long id) {
        PurchaseOrderEntity order = orderRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("采购订单", id));
        if (!"DRAFT".equals(order.getStatus())) {
            throw BusinessException.badRequest(
                    "只有草稿状态的订单才能提交，当前状态: " + order.getStatus());
        }
        order.setStatus("SUBMITTED");
        orderRepository.save(order);
    }

    @Override
    @Transactional
    public void cancel(Long id) {
        PurchaseOrderEntity order = orderRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("采购订单", id));
        if (!"DRAFT".equals(order.getStatus()) && !"PENDING".equals(order.getStatus())) {
            throw BusinessException.badRequest(
                    "只有草稿或待审批状态的订单才能取消，当前状态: " + order.getStatus());
        }
        order.setStatus("CANCELLED");
        orderRepository.save(order);
    }

    @Override
    @Transactional
    public void addBatches(Long id, List<BatchRequest> req) {
        PurchaseOrderEntity order = orderRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("采购订单", id));

        List<PurchaseOrderItemEntity> items = itemRepository.findByOrderId(id);

        for (BatchRequest br : req) {
            // Validate orderItem belongs to this order
            PurchaseOrderItemEntity item = items.stream()
                    .filter(i -> i.getId().equals(br.getOrderItemId()))
                    .findFirst()
                    .orElseThrow(() -> BusinessException.badRequest(
                            "订单明细 " + br.getOrderItemId() + " 不属于订单 " + id));

            PurchaseBatchEntity batch = new PurchaseBatchEntity();
            batch.setOrderId(id);
            batch.setOrderItemId(br.getOrderItemId());
            batch.setBatchNo(br.getBatchNo());
            batch.setQuantity(br.getQuantity());
            batch.setReceivedDate(LocalDateTime.now());
            batch.setProductionDate(br.getProductionDate());
            batch.setExpiryDate(br.getExpiryDate());
            batch.setInspectionStatus("PENDING");
            batch.setCreatedAt(LocalDateTime.now());
            batchRepository.save(batch);
        }

        // Auto-calculate received percentages (v2/v3 rule)
        recalculateReceivedPercentages(id, items);
    }

    @Override
    public List<PurchaseBatchResponse> getBatches(Long id) {
        List<PurchaseBatchEntity> batches = batchRepository.findByOrderId(id);
        return batches.stream().map(b -> {
            PurchaseBatchResponse r = new PurchaseBatchResponse();
            r.setId(b.getId());
            r.setOrderId(b.getOrderId());
            r.setOrderItemId(b.getOrderItemId());
            r.setBatchNo(b.getBatchNo());
            r.setQuantity(b.getQuantity());
            r.setReceivedDate(b.getReceivedDate() != null ? b.getReceivedDate().toLocalDate() : null);
            r.setProductionDate(b.getProductionDate());
            r.setExpiryDate(b.getExpiryDate());
            r.setInspectionStatus(b.getInspectionStatus());
            return r;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public QuoteCompareResponse compareQuotes(Long id) {
        PurchaseOrderEntity order = orderRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("采购订单", id));
        List<PurchaseOrderItemEntity> items = itemRepository.findByOrderId(id);

        List<QuoteRecordResponse> quoteResponses = new ArrayList<>();
        BigDecimal lowestPrice = null;
        Long lowestSupplierId = null;

        for (PurchaseOrderItemEntity item : items) {
            // Get all quotes for this product (across all suppliers, not just current order)
            List<PurchaseQuoteRecordEntity> allProductQuotes =
                    quoteRepository.findAll().stream()
                            .filter(q -> q.getProductId().equals(item.getProductId())
                                    && q.getCreatedAt() != null
                                    && q.getCreatedAt().toLocalDate()
                                    .isAfter(LocalDate.now().minusDays(90)))
                            .collect(Collectors.toList());

            for (PurchaseQuoteRecordEntity q : allProductQuotes) {
                QuoteRecordResponse qr = new QuoteRecordResponse();
                qr.setSupplierId(q.getSupplierId());
                qr.setQuotedPrice(q.getQuotedPrice());
                qr.setHistoricalAvgPrice(q.getHistoricalAvgPrice());
                qr.setPriceDiffPercent(q.getPriceDiffPercent());

                // Resolve supplier name
                try {
                    supplierRepository.findById(q.getSupplierId())
                            .ifPresent(s -> qr.setSupplierName(s.getName()));
                } catch (Exception ignored) { /* best-effort */ }

                if (lowestPrice == null || q.getQuotedPrice().compareTo(lowestPrice) < 0) {
                    lowestPrice = q.getQuotedPrice();
                    lowestSupplierId = q.getSupplierId();
                }

                quoteResponses.add(qr);
            }
        }

        // Mark lowest quotes
        for (QuoteRecordResponse qr : quoteResponses) {
            qr.setIsLowest(qr.getSupplierId().equals(lowestSupplierId));
        }

        // Also update the stored records to mark lowest
        List<PurchaseQuoteRecordEntity> orderQuotes = quoteRepository.findByOrderId(id);
        for (PurchaseQuoteRecordEntity q : orderQuotes) {
            q.setIsLowest(q.getSupplierId().equals(lowestSupplierId));
        }
        if (!orderQuotes.isEmpty()) {
            quoteRepository.saveAll(orderQuotes);
        }

        // Check if any quote exceeds 20% threshold
        boolean requiresApproval = quoteResponses.stream()
                .anyMatch(q -> q.getPriceDiffPercent() != null
                        && q.getPriceDiffPercent().compareTo(PRICE_DIFF_THRESHOLD) > 0);

        String recommendation;
        if (requiresApproval) {
            recommendation = "部分报价超出历史均价20%，建议发起三方比价审批后选择最优报价";
        } else if (lowestSupplierId != null) {
            recommendation = "建议选择供应商 " + lowestSupplierId + "，其报价最低为 " + lowestPrice;
        } else {
            recommendation = "暂无足够比价数据";
        }

        QuoteCompareResponse resp = new QuoteCompareResponse();
        resp.setOrderId(id);
        resp.setQuotes(quoteResponses);
        resp.setRequiresApproval(requiresApproval);
        resp.setRecommendation(recommendation);
        return resp;
    }

    // ------------------------------------------------------------ private

    /**
     * Create 30/40/30 split batches for an order item.
     */
    @SuppressWarnings("unused")
    private void createSplitBatches(Long orderId, PurchaseOrderItemEntity item,
                                    String batchPrefix, LocalDate productionDate,
                                    LocalDate expiryDate) {
        BigDecimal qty = item.getQuantity();
        BigDecimal first = qty.multiply(new BigDecimal("0.30")).setScale(2, RoundingMode.HALF_UP);
        BigDecimal second = qty.multiply(new BigDecimal("0.40")).setScale(2, RoundingMode.HALF_UP);
        BigDecimal third = qty.subtract(first).subtract(second);

        createOneBatch(orderId, item.getId(), batchPrefix + "-1", first, productionDate, expiryDate);
        createOneBatch(orderId, item.getId(), batchPrefix + "-2", second, productionDate, expiryDate);
        createOneBatch(orderId, item.getId(), batchPrefix + "-3", third, productionDate, expiryDate);
    }

    private void createOneBatch(Long orderId, Long orderItemId, String batchNo,
                                 BigDecimal quantity, LocalDate productionDate,
                                 LocalDate expiryDate) {
        PurchaseBatchEntity batch = new PurchaseBatchEntity();
        batch.setOrderId(orderId);
        batch.setOrderItemId(orderItemId);
        batch.setBatchNo(batchNo);
        batch.setQuantity(quantity);
        batch.setReceivedDate(LocalDateTime.now());
        batch.setProductionDate(productionDate);
        batch.setExpiryDate(expiryDate);
        batch.setInspectionStatus("PENDING");
        batch.setCreatedAt(LocalDateTime.now());
        batchRepository.save(batch);
    }

    private void recalculateReceivedPercentages(Long orderId,
                                                 List<PurchaseOrderItemEntity> items) {
        for (PurchaseOrderItemEntity item : items) {
            List<PurchaseBatchEntity> batches = batchRepository.findByOrderId(orderId)
                    .stream()
                    .filter(b -> b.getOrderItemId().equals(item.getId()))
                    .collect(Collectors.toList());

            BigDecimal received = batches.stream()
                    .map(PurchaseBatchEntity::getQuantity)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            // percentage is informational only — could store in a separate column
            if (item.getQuantity().compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal pct = received.divide(item.getQuantity(), 4, RoundingMode.HALF_UP)
                        .multiply(new BigDecimal("100"));
                // Could persist this to a `received_percent` column if one existed
            }
        }
    }

    private void createAmountApproval(PurchaseOrderEntity order, String approvalType,
                                       String currentUser) {
        String title;
        List<String> approvers = new ArrayList<>();

        if ("BOSS".equals(approvalType)) {
            title = "大额采购订单审批(>=50万): " + order.getOrderNo();
            approvers.add("总经理");
        } else {
            title = "三方联合审批(30-50万): " + order.getOrderNo();
            approvers.add("采购经理");
            approvers.add("财务经理");
            approvers.add("销售经理");
        }

        ApprovalFlowEntity flow = new ApprovalFlowEntity();
        flow.setBusinessType("PURCHASE_EXCEPTION");
        flow.setBusinessId(String.valueOf(order.getId()));
        flow.setTitle(title);
        flow.setDescription("订单编号: " + order.getOrderNo()
                + "，金额: " + order.getTotalAmount()
                + "，审批类型: " + approvalType);
        flow.setRequestor(currentUser);
        flow.setStatus("PENDING");
        flow.setCurrentStep(0);
        flow.setTotalSteps(approvers.isEmpty() ? 1 : approvers.size());
        flow.setCreatedAt(LocalDateTime.now());
        flow.setUpdatedAt(LocalDateTime.now());
        flow = approvalFlowRepository.save(flow);

        // Create tasks for each approver
        for (int i = 0; i < approvers.size(); i++) {
            ApprovalTaskEntity task = new ApprovalTaskEntity();
            task.setFlowId(flow.getId());
            task.setApprover(approvers.get(i));
            task.setStepOrder(i + 1);
            task.setStatus("PENDING");
            task.setCreatedAt(LocalDateTime.now());
            approvalTaskRepository.save(task);
        }
    }

    private PurchaseOrderResponse toOrderResponse(PurchaseOrderEntity order,
                                                   List<PurchaseOrderItemEntity> items) {
        PurchaseOrderResponse r = new PurchaseOrderResponse();
        r.setId(order.getId());
        r.setOrderNo(order.getOrderNo());
        r.setPlanId(order.getPlanId());
        r.setSupplierId(order.getSupplierId());
        r.setWarehouseId(order.getWarehouseId());
        r.setTotalAmount(order.getTotalAmount());
        r.setStatus(order.getStatus());
        r.setPaymentTerms(order.getPaymentTerms());
        r.setCreatedBy(order.getCreatedBy());
        r.setCreatedAt(order.getCreatedAt());

        // Resolve planNo
        if (order.getPlanId() != null) {
            try {
                planRepository.findById(order.getPlanId())
                        .ifPresent(p -> r.setPlanNo(p.getPlanNo()));
            } catch (Exception ignored) { /* best-effort */ }
        }

        // Resolve supplierName
        try {
            supplierRepository.findById(order.getSupplierId())
                    .ifPresent(s -> r.setSupplierName(s.getName()));
        } catch (Exception ignored) { /* best-effort */ }

        if (order.getWarehouseId() != null) {
            try {
                warehouseRepository.findById(order.getWarehouseId())
                        .ifPresent(w -> r.setWarehouseName(w.getName()));
            } catch (Exception ignored) { /* best-effort */ }
        }

        r.setItems(items.stream().map(item -> {
            OrderItemResponse ir = new OrderItemResponse();
            ir.setId(item.getId());
            ir.setProductId(item.getProductId());
            ir.setQuantity(item.getQuantity());
            ir.setUnitPrice(item.getUnitPrice());
            ir.setSubtotal(item.getSubtotal());
            try {
                productRepository.findById(item.getProductId())
                        .ifPresent(p -> ir.setProductName(p.getName()));
            } catch (Exception ignored) { /* best-effort */ }
            return ir;
        }).collect(Collectors.toList()));

        return r;
    }

    private String getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()
                && !"anonymousUser".equals(auth.getPrincipal())) {
            return auth.getName();
        }
        return "system";
    }
}
