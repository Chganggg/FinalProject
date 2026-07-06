package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.audit.AuditService;
import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.InventoryBatchEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryExpiryTaskEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryInboundEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryInboundItemEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryLockEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryMovementEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryOutboundEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryQualityRecordEntity;
import com.agrimanage.infrastructure.persistence.entity.ProductEntity;
import com.agrimanage.infrastructure.persistence.entity.WarehouseLocationEntity;
import com.agrimanage.infrastructure.persistence.repository.InventoryBatchRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryExpiryTaskRepository;
import com.agrimanage.infrastructure.persistence.repository.SupplierRepository;
import com.agrimanage.infrastructure.persistence.repository.WarehouseRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryInboundItemRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryInboundRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryLockRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryMovementRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryOutboundRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryQualityRecordRepository;
import com.agrimanage.infrastructure.persistence.repository.ProductRepository;
import com.agrimanage.infrastructure.persistence.repository.WarehouseLocationRepository;
import com.agrimanage.interfaces.dto.BatchResponse;
import com.agrimanage.interfaces.dto.CapitalOccupationResponse;
import com.agrimanage.interfaces.dto.FifoOverrideRequest;
import com.agrimanage.interfaces.dto.FifoRecommendation;
import com.agrimanage.interfaces.dto.InboundItemRequest;
import com.agrimanage.interfaces.dto.InboundItemResponse;
import com.agrimanage.interfaces.dto.InboundRequest;
import com.agrimanage.interfaces.dto.InboundResponse;
import com.agrimanage.interfaces.dto.InventoryAvailableResponse;
import com.agrimanage.interfaces.dto.InventorySummaryResponse;
import com.agrimanage.interfaces.dto.LockBatchRequest;
import com.agrimanage.interfaces.dto.MovementResponse;
import com.agrimanage.interfaces.dto.OutboundExecuteRequest;
import com.agrimanage.interfaces.dto.OutboundItemRequest;
import com.agrimanage.interfaces.dto.OutboundRecommendRequest;
import com.agrimanage.interfaces.dto.OutboundRecommendResponse;
import com.agrimanage.interfaces.dto.OutboundResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.QualityCheckRequest;
import com.agrimanage.interfaces.dto.UnlockRequest;
import com.agrimanage.interfaces.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

    private final InventoryInboundRepository inboundRepository;
    private final InventoryInboundItemRepository inboundItemRepository;
    private final InventoryBatchRepository batchRepository;
    private final InventoryMovementRepository movementRepository;
    private final InventoryLockRepository lockRepository;
    private final InventoryOutboundRepository outboundRepository;
    private final InventoryExpiryTaskRepository expiryTaskRepository;
    private final InventoryQualityRecordRepository qualityRecordRepository;
    private final ProductRepository productRepository;
    private final WarehouseLocationRepository locationRepository;
    private final SupplierRepository supplierRepository;
    private final WarehouseRepository warehouseRepository;
    private final AuditService auditService;

    // ==================== Inbound ====================

    @Override
    @Transactional
    public InboundResponse createInbound(InboundRequest req) {
        if (req.getItems() == null || req.getItems().isEmpty()) {
            throw BusinessException.badRequest("入库明细不能为空");
        }

        String inboundNo = "IB" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));

        InventoryInboundEntity inbound = new InventoryInboundEntity();
        inbound.setInboundNo(inboundNo);
        inbound.setSupplierId(req.getSupplierId());
        inbound.setWarehouseId(req.getWarehouseId());
        inbound.setStatus("DRAFT");
        inbound.setCreatedAt(LocalDateTime.now());
        inbound = inboundRepository.save(inbound);

        BigDecimal totalQty = BigDecimal.ZERO;
        BigDecimal totalAmt = BigDecimal.ZERO;
        List<InboundItemResponse> itemResponses = new ArrayList<>();

        for (InboundItemRequest itemReq : req.getItems()) {
            validateInboundItem(itemReq);

            ProductEntity product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> BusinessException.notFound("产品", itemReq.getProductId()));

            if (itemReq.getLocationId() != null) {
                WarehouseLocationEntity location = locationRepository.findById(itemReq.getLocationId())
                        .orElseThrow(() -> BusinessException.notFound("库位", itemReq.getLocationId()));
                validateToxicityLocation(product.getToxicityLevel(), location);
            }

            if (itemReq.getMoistureContent() != null && product.getMoistureThreshold() != null
                    && itemReq.getMoistureContent().compareTo(product.getMoistureThreshold()) > 0) {
                throw BusinessException.badRequest(
                        "含水率超标: " + itemReq.getMoistureContent() + " > 产品阈值 " + product.getMoistureThreshold());
            }

            InventoryInboundItemEntity item = new InventoryInboundItemEntity();
            item.setInboundId(inbound.getId());
            item.setProductId(itemReq.getProductId());
            item.setBatchNo(itemReq.getBatchNo());
            item.setProductionDate(itemReq.getProductionDate());
            item.setExpiryDate(itemReq.getExpiryDate());
            item.setQuantity(itemReq.getQuantity());
            item.setUnitPrice(itemReq.getUnitPrice());
            item.setMoistureContent(itemReq.getMoistureContent());
            item.setLocationId(itemReq.getLocationId());
            item.setToxicityLevel(itemReq.getToxicityLevel());
            inboundItemRepository.save(item);

            totalQty = totalQty.add(itemReq.getQuantity());
            BigDecimal itemTotal = itemReq.getQuantity().multiply(
                    itemReq.getUnitPrice() != null ? itemReq.getUnitPrice() : BigDecimal.ZERO);
            totalAmt = totalAmt.add(itemTotal);

            InboundItemResponse itemResp = new InboundItemResponse();
            itemResp.setId(item.getId());
            itemResp.setProductId(itemReq.getProductId());
            itemResp.setProductName(product.getName());
            itemResp.setBatchNo(itemReq.getBatchNo());
            itemResp.setProductionDate(itemReq.getProductionDate());
            itemResp.setExpiryDate(itemReq.getExpiryDate());
            itemResp.setQuantity(itemReq.getQuantity());
            itemResp.setUnitPrice(itemReq.getUnitPrice());
            itemResp.setMoistureContent(itemReq.getMoistureContent());
            itemResp.setLocationId(itemReq.getLocationId());
            itemResp.setToxicityLevel(itemReq.getToxicityLevel());
            itemResponses.add(itemResp);
        }

        inbound.setTotalQuantity(totalQty);
        inbound.setTotalAmount(totalAmt);
        inbound.setStatus("DRAFT");
        inboundRepository.save(inbound);

        auditService.logCreate(getCurrentUsername(), "INBOUND", String.valueOf(inbound.getId()),
                "创建入库单: " + inboundNo);

        InboundResponse resp = new InboundResponse();
        resp.setId(inbound.getId());
        resp.setInboundNo(inboundNo);
        resp.setSupplierId(inbound.getSupplierId());
        resp.setWarehouseId(inbound.getWarehouseId());
        resp.setStatus("DRAFT");
        resp.setTotalQuantity(totalQty);
        resp.setTotalAmount(totalAmt);
        resp.setItems(itemResponses);
        resp.setCreatedAt(inbound.getCreatedAt());
        return resp;
    }

    @Override
    public PageResponse<InboundResponse> listInbounds(int page, int size) {
        List<InventoryInboundEntity> all = inboundRepository.findAll();
        List<InboundResponse> content = all.stream()
                .skip((long) page * size).limit(size)
                .map(inbound -> {
                    InboundResponse r = new InboundResponse();
                    r.setId(inbound.getId());
                    r.setInboundNo(inbound.getInboundNo());
                    r.setSupplierId(inbound.getSupplierId());
                    r.setSupplierName(inbound.getSupplierId() != null ?
                            supplierRepository.findById(inbound.getSupplierId()).map(s -> s.getName()).orElse(null) : null);
                    r.setWarehouseId(inbound.getWarehouseId());
                    r.setWarehouseName(inbound.getWarehouseId() != null ?
                            warehouseRepository.findById(inbound.getWarehouseId()).map(w -> w.getName()).orElse(null) : null);
                    r.setStatus(inbound.getStatus());
                    r.setTotalQuantity(inbound.getTotalQuantity());
                    r.setTotalAmount(inbound.getTotalAmount());
                    r.setCreatedAt(inbound.getCreatedAt());
                    return r;
                }).collect(Collectors.toList());
        PageResponse<InboundResponse> resp = new PageResponse<>();
        resp.setContent(content);
        resp.setPage(page);
        resp.setSize(size);
        resp.setTotalElements(all.size());
        resp.setTotalPages((int) Math.ceil((double) all.size() / size));
        return resp;
    }

    @Override
    public InboundResponse getInbound(Long id) {
        InventoryInboundEntity inbound = inboundRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("入库单", id));

        List<InventoryInboundItemEntity> items = inboundItemRepository.findByInboundId(id);
        List<InboundItemResponse> itemResps = items.stream().map(item -> {
            InboundItemResponse r = new InboundItemResponse();
            r.setId(item.getId());
            r.setProductId(item.getProductId());
            r.setBatchNo(item.getBatchNo());
            r.setProductionDate(item.getProductionDate());
            r.setExpiryDate(item.getExpiryDate());
            r.setQuantity(item.getQuantity());
            r.setUnitPrice(item.getUnitPrice());
            r.setMoistureContent(item.getMoistureContent());
            r.setLocationId(item.getLocationId());
            r.setToxicityLevel(item.getToxicityLevel());
            return r;
        }).collect(Collectors.toList());

        InboundResponse resp = new InboundResponse();
        resp.setId(inbound.getId());
        resp.setInboundNo(inbound.getInboundNo());
        resp.setSupplierId(inbound.getSupplierId());
        resp.setWarehouseId(inbound.getWarehouseId());
        resp.setStatus(inbound.getStatus());
        resp.setTotalQuantity(inbound.getTotalQuantity());
        resp.setTotalAmount(inbound.getTotalAmount());
        resp.setItems(itemResps);
        resp.setCreatedAt(inbound.getCreatedAt());
        return resp;
    }

    @Override
    @Transactional
    public void qualityCheck(Long id, QualityCheckRequest req) {
        InventoryInboundEntity inbound = inboundRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("入库单", id));

        inbound.setInspector(req.getInspector());
        inbound.setInspectedAt(LocalDateTime.now());
        inbound.setStatus("QUALITY_CHECKED");
        inboundRepository.save(inbound);

        List<InventoryInboundItemEntity> items = inboundItemRepository.findByInboundId(id);
        for (InventoryInboundItemEntity item : items) {
            InventoryQualityRecordEntity qr = new InventoryQualityRecordEntity();
            qr.setInspector(req.getInspector());
            qr.setInspectionType("INBOUND");
            qr.setResult(req.getResult());
            qr.setMoistureContent(req.getMoistureContent());
            qr.setToxicityCheck(req.getToxicityCheck());
            qr.setPassStatus(req.getPassStatus());
            qr.setCreatedAt(LocalDateTime.now());
            qualityRecordRepository.save(qr);
        }

        auditService.log(getCurrentUsername(), "QUALITY_CHECK", "INBOUND",
                String.valueOf(id), "入库质检: " + req.getResult(), null);
    }

    @Override
    @Transactional
    public void confirmInbound(Long id) {
        InventoryInboundEntity inbound = inboundRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("入库单", id));

        if (!"QUALITY_CHECKED".equals(inbound.getStatus()) && !"DRAFT".equals(inbound.getStatus())) {
            throw BusinessException.badRequest("当前状态不允许确认入库: " + inbound.getStatus());
        }

        List<InventoryInboundItemEntity> items = inboundItemRepository.findByInboundId(id);
        for (InventoryInboundItemEntity item : items) {
            InventoryBatchEntity batch = new InventoryBatchEntity();
            batch.setProductId(item.getProductId());
            batch.setWarehouseId(inbound.getWarehouseId());
            batch.setLocationId(item.getLocationId());
            batch.setBatchNo(item.getBatchNo());
            batch.setProductionDate(item.getProductionDate());
            batch.setExpiryDate(item.getExpiryDate());
            batch.setQuantity(item.getQuantity());
            batch.setAvailableQuantity(item.getQuantity());
            batch.setLockedQuantity(BigDecimal.ZERO);
            batch.setMoistureContent(item.getMoistureContent());
            batch.setToxicityLevel(item.getToxicityLevel());
            batch.setSupplierId(inbound.getSupplierId());
            batch.setUnitPrice(item.getUnitPrice());
            batch.setInspectionStatus("PASSED");
            batch.setStatus("NORMAL");
            batch.setCreatedAt(LocalDateTime.now());
            batchRepository.save(batch);

            InventoryMovementEntity movement = new InventoryMovementEntity();
            movement.setBatchId(batch.getId());
            movement.setProductId(item.getProductId());
            movement.setMovementType("INBOUND");
            movement.setQuantity(item.getQuantity());
            movement.setReferenceType("INBOUND");
            movement.setReferenceId(String.valueOf(inbound.getId()));
            movement.setOperator(getCurrentUsername());
            movement.setCreatedAt(LocalDateTime.now());
            movementRepository.save(movement);
        }

        inbound.setStatus("CONFIRMED");
        inbound.setConfirmedBy(getCurrentUsername());
        inbound.setConfirmedAt(LocalDateTime.now());
        inboundRepository.save(inbound);

        auditService.log(getCurrentUsername(), "CONFIRM_INBOUND", "INBOUND",
                String.valueOf(id), "确认入库", null);
    }

    // ==================== Outbound / FIFO ====================

    @Override
    public OutboundRecommendResponse recommendOutbound(OutboundRecommendRequest req) {
        List<InventoryBatchEntity> batches = batchRepository
                .findByProductIdAndStatusOrderByProductionDateAscCreatedAtAscBatchNoAsc(
                        req.getProductId(), "NORMAL");

        batches = batches.stream()
                .filter(b -> req.getWarehouseId() == null || req.getWarehouseId().equals(b.getWarehouseId()))
                .filter(b -> b.getExpiryDate() == null || b.getExpiryDate().isAfter(LocalDate.now().plusDays(30)))
                .filter(b -> b.getAvailableQuantity().compareTo(BigDecimal.ZERO) > 0)
                .collect(Collectors.toList());

        List<FifoRecommendation> recommendations = new ArrayList<>();
        BigDecimal remaining = req.getQuantity();
        for (InventoryBatchEntity batch : batches) {
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) break;
            FifoRecommendation rec = new FifoRecommendation();
            rec.setBatchId(batch.getId());
            rec.setBatchNo(batch.getBatchNo());
            rec.setAvailableQuantity(batch.getAvailableQuantity());
            rec.setProductionDate(batch.getProductionDate());
            rec.setExpiryDate(batch.getExpiryDate());
            recommendations.add(rec);
            remaining = remaining.subtract(batch.getAvailableQuantity().min(remaining));
        }

        OutboundRecommendResponse resp = new OutboundRecommendResponse();
        resp.setRecommendations(recommendations);
        return resp;
    }

    @Override
    @Transactional
    public OutboundResponse executeOutbound(OutboundExecuteRequest req) {
        String outboundNo = "OB" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));

        InventoryOutboundEntity outbound = new InventoryOutboundEntity();
        outbound.setOutboundNo(outboundNo);
        outbound.setOrderId(req.getOrderId());
        outbound.setStatus("DRAFT");
        outbound.setCreatedAt(LocalDateTime.now());
        outbound = outboundRepository.save(outbound);

        BigDecimal totalQty = BigDecimal.ZERO;

        for (OutboundItemRequest itemReq : req.getItems()) {
            InventoryBatchEntity batch = batchRepository.findById(itemReq.getBatchId())
                    .orElseThrow(() -> BusinessException.notFound("批次", itemReq.getBatchId()));

            if (batch.getExpiryDate() != null
                    && batch.getExpiryDate().isBefore(LocalDate.now().plusDays(30))) {
                throw BusinessException.badRequest(
                        "批次 " + batch.getBatchNo() + " 效期不足30天，已锁定无法出库");
            }

            if (itemReq.getQuantity().compareTo(batch.getAvailableQuantity()) > 0) {
                throw BusinessException.badRequest(
                        "批次 " + batch.getBatchNo() + " 库存不足，禁止负库存出库。可用: "
                                + batch.getAvailableQuantity() + ", 请求: " + itemReq.getQuantity());
            }

            batch.setAvailableQuantity(batch.getAvailableQuantity().subtract(itemReq.getQuantity()));
            batch.setUpdatedAt(LocalDateTime.now());
            batchRepository.save(batch);

            InventoryMovementEntity movement = new InventoryMovementEntity();
            movement.setBatchId(batch.getId());
            movement.setProductId(batch.getProductId());
            movement.setMovementType("OUTBOUND");
            movement.setQuantity(itemReq.getQuantity());
            movement.setReferenceType("OUTBOUND");
            movement.setReferenceId(String.valueOf(outbound.getId()));
            movement.setOperator(getCurrentUsername());
            movement.setCreatedAt(LocalDateTime.now());
            movementRepository.save(movement);

            totalQty = totalQty.add(itemReq.getQuantity());
        }

        outbound.setTotalQuantity(totalQty);
        outbound.setStatus("COMPLETED");
        outbound.setOperator(getCurrentUsername());
        outboundRepository.save(outbound);

        auditService.log(getCurrentUsername(), "OUTBOUND", "OUTBOUND",
                String.valueOf(outbound.getId()), "FIFO出库: " + outboundNo, null);

        OutboundResponse resp = new OutboundResponse();
        resp.setId(outbound.getId());
        resp.setOutboundNo(outboundNo);
        resp.setTotalQuantity(totalQty);
        resp.setStatus("COMPLETED");
        resp.setCreatedAt(outbound.getCreatedAt());
        return resp;
    }

    @Override
    @Transactional
    public void fifoOverrideRequest(FifoOverrideRequest req) {
        auditService.log(getCurrentUsername(), "FIFO_OVERRIDE_REQUEST", "INVENTORY",
                null, "FIFO覆写请求: " + req.getReason(), null);
    }

    // ==================== Batch ====================

    @Override
    public PageResponse<InventoryAvailableResponse> getAvailable(int page, int size, Long productId) {
        List<InventoryBatchEntity> batches;
        if (productId != null) {
            batches = batchRepository.findByProductIdAndStatus(productId, "NORMAL");
        } else {
            batches = batchRepository.findAll().stream()
                    .filter(b -> "NORMAL".equals(b.getStatus()))
                    .collect(Collectors.toList());
        }

        List<InventoryAvailableResponse> content = batches.stream()
                .filter(b -> b.getAvailableQuantity().compareTo(BigDecimal.ZERO) > 0)
                .map(this::toAvailableResponse)
                .skip((long) page * size).limit(size)
                .collect(Collectors.toList());

        PageResponse<InventoryAvailableResponse> resp = new PageResponse<>();
        resp.setContent(content);
        resp.setPage(page);
        resp.setSize(size);
        resp.setTotalElements(content.size());
        resp.setTotalPages((int) Math.ceil((double) content.size() / size));
        return resp;
    }

    @Override
    public PageResponse<BatchResponse> listBatches(int page, int size, Long productId) {
        List<InventoryBatchEntity> batches;
        if (productId != null) {
            batches = batchRepository.findByProductId(productId);
        } else {
            batches = batchRepository.findAll();
        }

        List<BatchResponse> content = batches.stream()
                .map(this::toBatchResponse)
                .skip((long) page * size).limit(size)
                .collect(Collectors.toList());

        PageResponse<BatchResponse> resp = new PageResponse<>();
        resp.setContent(content);
        resp.setPage(page);
        resp.setSize(size);
        resp.setTotalElements(batches.size());
        resp.setTotalPages((int) Math.ceil((double) batches.size() / size));
        return resp;
    }

    @Override
    public BatchResponse getBatch(Long id) {
        InventoryBatchEntity batch = batchRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("批次", id));
        return toBatchResponse(batch);
    }

    @Override
    @Transactional
    public void lockBatch(Long id, LockBatchRequest req) {
        InventoryBatchEntity batch = batchRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("批次", id));

        if (req.getQuantity().compareTo(batch.getAvailableQuantity()) > 0) {
            throw BusinessException.badRequest("锁定数量超过可用数量: " + batch.getAvailableQuantity());
        }

        batch.setLockedQuantity(batch.getLockedQuantity().add(req.getQuantity()));
        batch.setAvailableQuantity(batch.getAvailableQuantity().subtract(req.getQuantity()));
        if (batch.getAvailableQuantity().compareTo(BigDecimal.ZERO) == 0) {
            batch.setStatus("LOCKED");
        }
        batchRepository.save(batch);

        InventoryLockEntity lock = new InventoryLockEntity();
        lock.setBatchId(id);
        lock.setQuantity(req.getQuantity());
        lock.setLockReason(req.getLockReason());
        lock.setLockType(req.getLockType());
        lock.setLockedBy(getCurrentUsername());
        lock.setLockedAt(LocalDateTime.now());
        lockRepository.save(lock);

        auditService.log(getCurrentUsername(), "LOCK_BATCH", "BATCH",
                String.valueOf(id), "锁定批次: " + req.getQuantity() + ", 原因: " + req.getLockReason(), null);
    }

    @Override
    @Transactional
    public void unlockRequest(Long id, UnlockRequest req) {
        InventoryBatchEntity batch = batchRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("批次", id));

        auditService.log(getCurrentUsername(), "UNLOCK_REQUEST", "BATCH",
                String.valueOf(id), "解锁请求: " + req.getReason(), null);
    }

    // ==================== Monitoring ====================

    @Override
    public PageResponse<MovementResponse> listMovements(int page, int size) {
        List<InventoryMovementEntity> all = movementRepository.findAll();
        List<MovementResponse> content = all.stream()
                .skip((long) page * size).limit(size)
                .map(m -> {
                    MovementResponse r = new MovementResponse();
                    r.setId(m.getId());
                    r.setBatchId(m.getBatchId());
                    r.setProductId(m.getProductId());
                    if (m.getBatchId() != null) {
                        batchRepository.findById(m.getBatchId()).ifPresent(batch -> {
                            r.setBatchNo(batch.getBatchNo());
                            if (r.getProductId() == null) {
                                r.setProductId(batch.getProductId());
                            }
                        });
                    }
                    if (r.getProductId() != null) {
                        productRepository.findById(r.getProductId())
                                .ifPresent(product -> r.setProductName(product.getName()));
                    }
                    r.setMovementType(m.getMovementType());
                    r.setQuantity(m.getQuantity());
                    r.setReferenceType(m.getReferenceType());
                    r.setReferenceId(String.valueOf(m.getReferenceId()));
                    r.setOperator(m.getOperator());
                    r.setCreatedAt(m.getCreatedAt());
                    return r;
                }).collect(Collectors.toList());

        PageResponse<MovementResponse> resp = new PageResponse<>();
        resp.setContent(content);
        resp.setPage(page);
        resp.setSize(size);
        resp.setTotalElements(all.size());
        resp.setTotalPages((int) Math.ceil((double) all.size() / size));
        return resp;
    }

    @Override
    public InventorySummaryResponse getSummary() {
        List<InventoryBatchEntity> all = batchRepository.findAll();
        InventorySummaryResponse summary = new InventorySummaryResponse();
        summary.setTotalProducts((int) all.stream().map(InventoryBatchEntity::getProductId).distinct().count());
        summary.setTotalBatches(all.size());
        summary.setTotalQuantity(all.stream()
                .map(InventoryBatchEntity::getQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        summary.setTotalValue(all.stream()
                .map(b -> b.getQuantity().multiply(
                        b.getUnitPrice() != null ? b.getUnitPrice() : BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        summary.setExpiringBatches((int) all.stream()
                .filter(b -> b.getExpiryDate() != null
                        && b.getExpiryDate().isBefore(LocalDate.now().plusDays(90)))
                .count());
        summary.setLockedBatches((int) all.stream()
                .filter(b -> "LOCKED".equals(b.getStatus())).count());
        return summary;
    }

    @Override
    public CapitalOccupationResponse getCapitalOccupation() {
        InventorySummaryResponse summary = getSummary();
        BigDecimal totalCapital = summary.getTotalValue();
        CapitalOccupationResponse resp = new CapitalOccupationResponse();
        resp.setTotalCapital(totalCapital);
        resp.setInventoryCapital(totalCapital);
        resp.setRatio(totalCapital.compareTo(BigDecimal.ZERO) > 0 ? BigDecimal.ONE : BigDecimal.ZERO);
        resp.setWarningLevel(totalCapital.compareTo(new BigDecimal("10000000")) > 0 ? "HIGH" : "NORMAL");
        return resp;
    }

    @Override
    @Transactional
    public void negativeStockCheck() {
        List<InventoryBatchEntity> all = batchRepository.findAll();
        List<String> negativeBatches = new ArrayList<>();
        for (InventoryBatchEntity b : all) {
            if (b.getAvailableQuantity().compareTo(BigDecimal.ZERO) < 0) {
                negativeBatches.add(b.getBatchNo() + " (" + b.getAvailableQuantity() + ")");
            }
        }
        if (!negativeBatches.isEmpty()) {
            throw BusinessException.badRequest("检测到负库存批次: " + String.join(", ", negativeBatches));
        }
    }

    // ==================== Validation ====================

    private void validateInboundItem(InboundItemRequest itemReq) {
        if (itemReq.getBatchNo() == null || itemReq.getBatchNo().isBlank())
            throw BusinessException.badRequest("批次号不能为空");
        if (itemReq.getProductionDate() == null)
            throw BusinessException.badRequest("生产日期不能为空");
        if (itemReq.getExpiryDate() == null)
            throw BusinessException.badRequest("过期日期不能为空");
        if (itemReq.getQuantity() == null || itemReq.getQuantity().compareTo(BigDecimal.ZERO) <= 0)
            throw BusinessException.badRequest("数量必须大于0");
        if (itemReq.getProductId() == null)
            throw BusinessException.badRequest("产品ID不能为空");
        if (itemReq.getLocationId() == null)
            throw BusinessException.badRequest("库位ID不能为空");
    }

    private void validateToxicityLocation(String toxicityLevel, WarehouseLocationEntity location) {
        if ("HIGH".equals(toxicityLevel) || "EXTREME".equals(toxicityLevel)) {
            String locType = location.getLocationType();
            if (!"ISOLATED".equals(locType) && !"DUAL_LOCK".equals(locType)) {
                throw BusinessException.badRequest(
                        "高毒/剧毒产品只能进入隔离(ISOLATED)或双锁(DUAL_LOCK)库位，当前库位类型: " + locType);
            }
        }
    }

    // ==================== Mappers ====================

    private InventoryAvailableResponse toAvailableResponse(InventoryBatchEntity b) {
        InventoryAvailableResponse r = new InventoryAvailableResponse();
        r.setBatchId(b.getId());
        r.setBatchNo(b.getBatchNo());
        r.setProductId(b.getProductId());
        r.setProductName(getProductName(b.getProductId()));
        r.setQuantity(b.getQuantity());
        r.setAvailableQuantity(b.getAvailableQuantity());
        r.setLockedQuantity(b.getLockedQuantity());
        r.setLocationCode(getLocationCode(b.getLocationId()));
        r.setExpiryDate(b.getExpiryDate());
        r.setStatus(b.getStatus());
        return r;
    }

    private BatchResponse toBatchResponse(InventoryBatchEntity b) {
        BatchResponse r = new BatchResponse();
        r.setId(b.getId());
        r.setProductId(b.getProductId());
        r.setProductName(getProductName(b.getProductId()));
        r.setBatchNo(b.getBatchNo());
        r.setWarehouseId(b.getWarehouseId());
        r.setLocationId(b.getLocationId());
        r.setLocationCode(getLocationCode(b.getLocationId()));
        r.setQuantity(b.getQuantity());
        r.setAvailableQuantity(b.getAvailableQuantity());
        r.setLockedQuantity(b.getLockedQuantity());
        r.setMoistureContent(b.getMoistureContent());
        r.setToxicityLevel(b.getToxicityLevel());
        r.setUnitPrice(b.getUnitPrice());
        r.setProductionDate(b.getProductionDate());
        r.setExpiryDate(b.getExpiryDate());
        r.setInspectionStatus(b.getInspectionStatus());
        r.setStatus(b.getStatus());
        r.setCreatedAt(b.getCreatedAt());
        return r;
    }

    private String getProductName(Long productId) {
        if (productId == null) return null;
        return productRepository.findById(productId).map(ProductEntity::getName).orElse(null);
    }

    private String getLocationCode(Long locationId) {
        if (locationId == null) return null;
        return locationRepository.findById(locationId)
                .map(WarehouseLocationEntity::getLocationCode).orElse(null);
    }

    private String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null ? "system" : authentication.getName();
    }
}
