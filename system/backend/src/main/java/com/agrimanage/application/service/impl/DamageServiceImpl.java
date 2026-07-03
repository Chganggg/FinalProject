package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.CostAdjustmentEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryBatchEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryDamageRecordEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryLockEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryMovementEntity;
import com.agrimanage.infrastructure.persistence.entity.ProductEntity;
import com.agrimanage.infrastructure.persistence.repository.CostAdjustmentRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryBatchRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryDamageRecordRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryLockRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryMovementRepository;
import com.agrimanage.infrastructure.persistence.repository.ProductRepository;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.DamageRequest;
import com.agrimanage.interfaces.dto.DamageResponse;
import com.agrimanage.interfaces.dto.DisposeRequest;
import com.agrimanage.interfaces.service.DamageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DamageServiceImpl implements DamageService {

    private static final String RECORD_NO_PREFIX = "DM";
    private static final String DISPOSAL_SCARP = "SCARP";
    private static final String DISPOSAL_RETURN_TO_SUPPLIER = "RETURN_TO_SUPPLIER";
    private static final String DISPOSAL_DISCOUNT_SALE = "DISCOUNT_SALE";

    private final InventoryDamageRecordRepository damageRecordRepository;
    private final InventoryBatchRepository batchRepository;
    private final InventoryLockRepository lockRepository;
    private final InventoryMovementRepository movementRepository;
    private final CostAdjustmentRepository costAdjustmentRepository;
    private final ProductRepository productRepository;

    @Override
    @Transactional
    public DamageResponse create(DamageRequest req) {
        log.info("Creating damage record by {}", getCurrentUsername());

        // Validate batch exists
        InventoryBatchEntity batch = batchRepository.findById(req.getBatchId())
                .orElseThrow(() -> BusinessException.notFound("批次", req.getBatchId()));

        // Validate required fields: batch, quantity, reason, photo_url, responsible_person
        // (必须包含扫码、照片、原因、数量、责任人)
        if (req.getQuantity() == null || req.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw BusinessException.badRequest("报损数量必须大于0");
        }
        if (req.getDamageReason() == null || req.getDamageReason().isBlank()) {
            throw BusinessException.badRequest("报损原因不能为空");
        }
        if (req.getPhotoUrl() == null || req.getPhotoUrl().isBlank()) {
            throw BusinessException.badRequest("报损必须上传照片");
        }
        if (req.getResponsiblePerson() == null || req.getResponsiblePerson().isBlank()) {
            throw BusinessException.badRequest("责任人不能为空");
        }

        // Check available quantity
        BigDecimal available = batch.getAvailableQuantity() != null
                ? batch.getAvailableQuantity() : BigDecimal.ZERO;
        if (req.getQuantity().compareTo(available) > 0) {
            throw BusinessException.badRequest("报损数量超过可用库存: 可用=" + available + ", 报损=" + req.getQuantity());
        }

        // Generate record_no: "DM" + yyyyMMdd + seq
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long todayCount = damageRecordRepository.findAll().stream()
                .filter(d -> d.getRecordNo() != null && d.getRecordNo().startsWith(RECORD_NO_PREFIX + datePart))
                .count();
        String recordNo = RECORD_NO_PREFIX + datePart + String.format("%03d", todayCount + 1);

        // Lock the damaged quantity in batch
        BigDecimal newLocked = (batch.getLockedQuantity() != null
                ? batch.getLockedQuantity() : BigDecimal.ZERO).add(req.getQuantity());
        BigDecimal newAvailable = available.subtract(req.getQuantity());

        batch.setLockedQuantity(newLocked);
        batch.setAvailableQuantity(newAvailable);
        batch.setUpdatedAt(LocalDateTime.now());
        batchRepository.save(batch);

        // Create lock record
        InventoryLockEntity lock = new InventoryLockEntity();
        lock.setBatchId(req.getBatchId());
        lock.setQuantity(req.getQuantity());
        lock.setLockReason("报损锁定: " + req.getDamageReason());
        lock.setLockType("DAMAGE");
        lock.setLockedBy(getCurrentUsername());
        lock.setLockedAt(LocalDateTime.now());
        lockRepository.save(lock);

        // Create damage record
        InventoryDamageRecordEntity damageRecord = new InventoryDamageRecordEntity();
        damageRecord.setRecordNo(recordNo);
        damageRecord.setBatchId(req.getBatchId());
        damageRecord.setProductId(batch.getProductId());
        damageRecord.setQuantity(req.getQuantity());
        damageRecord.setDamageReason(req.getDamageReason());
        damageRecord.setPhotoUrl(req.getPhotoUrl());
        damageRecord.setResponsiblePerson(req.getResponsiblePerson());
        damageRecord.setDisposalStatus("PENDING");
        damageRecord.setCreatedAt(LocalDateTime.now());

        damageRecord = damageRecordRepository.save(damageRecord);

        log.info("Damage record created: {} for batch {}, qty={}, locked", recordNo, batch.getBatchNo(), req.getQuantity());
        return toResponse(damageRecord);
    }

    @Override
    public PageResponse<DamageResponse> list(int page, int size) {
        Page<InventoryDamageRecordEntity> recordPage = damageRecordRepository.findAll(PageRequest.of(page, size));

        List<DamageResponse> content = recordPage.getContent().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());

        return new PageResponse<>(content, page, size,
                recordPage.getTotalElements(), recordPage.getTotalPages());
    }

    @Override
    public DamageResponse getById(Long id) {
        InventoryDamageRecordEntity record = damageRecordRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("报损记录", id));
        return toResponse(record);
    }

    @Override
    @Transactional
    public void dispose(Long id, DisposeRequest req) {
        log.info("Processing damage disposal for record {}: type={}", id, req.getDisposalType());

        InventoryDamageRecordEntity damageRecord = damageRecordRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("报损记录", id));

        if (!"PENDING".equals(damageRecord.getDisposalStatus())) {
            throw BusinessException.badRequest("报损记录状态不是待处理，无法处置");
        }

        InventoryBatchEntity batch = batchRepository.findById(damageRecord.getBatchId())
                .orElseThrow(() -> BusinessException.notFound("批次", damageRecord.getBatchId()));

        String disposalType = req.getDisposalType().toUpperCase();

        switch (disposalType) {
            case DISPOSAL_SCARP -> disposeAsScarp(damageRecord, batch);
            case DISPOSAL_RETURN_TO_SUPPLIER -> disposeAsReturn(damageRecord, batch);
            case DISPOSAL_DISCOUNT_SALE -> disposeAsDiscount(damageRecord, batch);
            default -> throw BusinessException.badRequest("不支持的处置方式: " + req.getDisposalType());
        }

        // Update damage status
        damageRecord.setDisposalType(disposalType);
        damageRecord.setDisposalStatus("COMPLETED");
        damageRecordRepository.save(damageRecord);

        log.info("Damage record {} disposed as {}", id, disposalType);
    }

    private void disposeAsScarp(InventoryDamageRecordEntity damageRecord, InventoryBatchEntity batch) {
        // SCARP (报废): Release locked qty, reduce batch qty, create cost record, link to finance
        log.info("Disposing as SCARP: releasing locked qty, reducing batch qty, creating cost record");

        BigDecimal damageQty = damageRecord.getQuantity();

        // Release locked quantity
        BigDecimal newLocked = (batch.getLockedQuantity() != null
                ? batch.getLockedQuantity() : BigDecimal.ZERO).subtract(damageQty);
        if (newLocked.compareTo(BigDecimal.ZERO) < 0) newLocked = BigDecimal.ZERO;
        batch.setLockedQuantity(newLocked);

        // Reduce batch quantity (scarp = total loss)
        BigDecimal newQty = batch.getQuantity().subtract(damageQty);
        if (newQty.compareTo(BigDecimal.ZERO) < 0) newQty = BigDecimal.ZERO;
        batch.setQuantity(newQty);
        batch.setUpdatedAt(LocalDateTime.now());
        batchRepository.save(batch);

        // Release lock record
        List<InventoryLockEntity> locks = lockRepository.findByBatchId(batch.getId());
        for (InventoryLockEntity lock : locks) {
            if ("DAMAGE".equals(lock.getLockType()) && lock.getReleasedAt() == null) {
                lock.setReleasedAt(LocalDateTime.now());
                lockRepository.save(lock);
            }
        }

        // Create cost record (联动库存和财务成本)
        BigDecimal unitCost = batch.getUnitPrice() != null ? batch.getUnitPrice() : BigDecimal.ZERO;
        BigDecimal totalCost = damageQty.multiply(unitCost);

        CostAdjustmentEntity costRecord = new CostAdjustmentEntity();
        costRecord.setAdjustmentNo("COST_SCARP_" + damageRecord.getRecordNo());
        costRecord.setBatchId(batch.getId());
        costRecord.setProductId(batch.getProductId());
        costRecord.setOriginalCost(totalCost);
        costRecord.setAdjustedCost(BigDecimal.ZERO); // Scarp = total write-off
        costRecord.setDifference(totalCost.negate());
        costRecord.setDifferencePercent(new BigDecimal("-1.0000"));
        costRecord.setReason("报废处置: " + damageRecord.getDamageReason());
        costRecord.setApprovedBy(getCurrentUsername());
        costRecord.setStatus("APPROVED");
        costRecord.setCreatedAt(LocalDateTime.now());
        costAdjustmentRepository.save(costRecord);

        // Create inventory movement record
        InventoryMovementEntity movement = new InventoryMovementEntity();
        movement.setBatchId(batch.getId());
        movement.setProductId(batch.getProductId());
        movement.setMovementType("SCARP_OUT");
        movement.setQuantity(damageQty);
        movement.setReferenceType("DAMAGE");
        movement.setReferenceId(String.valueOf(damageRecord.getId()));
        movement.setOperator(getCurrentUsername());
        movement.setCreatedAt(LocalDateTime.now());
        movementRepository.save(movement);

        log.info("Scarp disposal complete: qty={}, cost write-off={}", damageQty, totalCost);
    }

    private void disposeAsReturn(InventoryDamageRecordEntity damageRecord, InventoryBatchEntity batch) {
        // RETURN_TO_SUPPLIER (返厂): Create return movement, reduce batch quantity
        log.info("Disposing as RETURN_TO_SUPPLIER: creating return movement");

        BigDecimal damageQty = damageRecord.getQuantity();

        // Release locked quantity
        BigDecimal newLocked = (batch.getLockedQuantity() != null
                ? batch.getLockedQuantity() : BigDecimal.ZERO).subtract(damageQty);
        if (newLocked.compareTo(BigDecimal.ZERO) < 0) newLocked = BigDecimal.ZERO;
        batch.setLockedQuantity(newLocked);

        // Reduce batch quantity
        BigDecimal newQty = batch.getQuantity().subtract(damageQty);
        if (newQty.compareTo(BigDecimal.ZERO) < 0) newQty = BigDecimal.ZERO;
        batch.setQuantity(newQty);
        batch.setUpdatedAt(LocalDateTime.now());
        batchRepository.save(batch);

        // Release lock record
        List<InventoryLockEntity> locks = lockRepository.findByBatchId(batch.getId());
        for (InventoryLockEntity lock : locks) {
            if ("DAMAGE".equals(lock.getLockType()) && lock.getReleasedAt() == null) {
                lock.setReleasedAt(LocalDateTime.now());
                lockRepository.save(lock);
            }
        }

        // Create return movement
        InventoryMovementEntity movement = new InventoryMovementEntity();
        movement.setBatchId(batch.getId());
        movement.setProductId(batch.getProductId());
        movement.setMovementType("RETURN_TO_SUPPLIER");
        movement.setQuantity(damageQty);
        movement.setReferenceType("DAMAGE");
        movement.setReferenceId(String.valueOf(damageRecord.getId()));
        movement.setOperator(getCurrentUsername());
        movement.setCreatedAt(LocalDateTime.now());
        movementRepository.save(movement);

        log.info("Return to supplier complete: qty={}", damageQty);
    }

    private void disposeAsDiscount(InventoryDamageRecordEntity damageRecord, InventoryBatchEntity batch) {
        // DISCOUNT_SALE (降价销售): Unlock, mark for discount, update batch status
        log.info("Disposing as DISCOUNT_SALE: unlocking and marking for discount");

        BigDecimal damageQty = damageRecord.getQuantity();

        // Release locked quantity back to available
        BigDecimal newLocked = (batch.getLockedQuantity() != null
                ? batch.getLockedQuantity() : BigDecimal.ZERO).subtract(damageQty);
        if (newLocked.compareTo(BigDecimal.ZERO) < 0) newLocked = BigDecimal.ZERO;
        batch.setLockedQuantity(newLocked);

        // Restore available quantity (unlock)
        BigDecimal newAvailable = (batch.getAvailableQuantity() != null
                ? batch.getAvailableQuantity() : BigDecimal.ZERO).add(damageQty);
        batch.setAvailableQuantity(newAvailable);

        // Mark for discount - update batch status
        batch.setStatus("DISCOUNT_SALE");
        batch.setUpdatedAt(LocalDateTime.now());
        batchRepository.save(batch);

        // Release lock record
        List<InventoryLockEntity> locks = lockRepository.findByBatchId(batch.getId());
        for (InventoryLockEntity lock : locks) {
            if ("DAMAGE".equals(lock.getLockType()) && lock.getReleasedAt() == null) {
                lock.setReleasedAt(LocalDateTime.now());
                lockRepository.save(lock);
            }
        }

        log.info("Discount sale unlock complete: qty={}, batch status=DISCOUNT_SALE", damageQty);
    }

    private DamageResponse toResponse(InventoryDamageRecordEntity record) {
        DamageResponse response = new DamageResponse();
        response.setId(record.getId());
        response.setRecordNo(record.getRecordNo());
        response.setBatchId(record.getBatchId());
        response.setProductId(record.getProductId());
        response.setQuantity(record.getQuantity());
        response.setDamageReason(record.getDamageReason());
        response.setPhotoUrl(record.getPhotoUrl());
        response.setResponsiblePerson(record.getResponsiblePerson());
        response.setDisposalType(record.getDisposalType());
        response.setDisposalStatus(record.getDisposalStatus());
        response.setCreatedAt(record.getCreatedAt());

        // Get batch info
        if (record.getBatchId() != null) {
            batchRepository.findById(record.getBatchId()).ifPresent(b -> {
                response.setBatchNo(b.getBatchNo());
                if (b.getProductId() != null && response.getProductId() == null) {
                    response.setProductId(b.getProductId());
                }
            });
        }

        // Get product name
        if (response.getProductId() != null) {
            productRepository.findById(response.getProductId())
                    .ifPresent(p -> response.setProductName(p.getName()));
        }

        return response;
    }

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
