package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.audit.AuditService;
import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.InventoryBatchEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryExpiryTaskEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryLockEntity;
import com.agrimanage.infrastructure.persistence.entity.ProductEntity;
import com.agrimanage.infrastructure.persistence.repository.InventoryBatchRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryExpiryTaskRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryLockRepository;
import com.agrimanage.infrastructure.persistence.repository.ProductRepository;
import com.agrimanage.interfaces.dto.ExpiryActionRequest;
import com.agrimanage.interfaces.dto.ExpiryWarningResponse;
import com.agrimanage.interfaces.service.ExpiryService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExpiryServiceImpl implements ExpiryService {

    private final InventoryBatchRepository batchRepository;
    private final InventoryExpiryTaskRepository expiryTaskRepository;
    private final InventoryLockRepository lockRepository;
    private final ProductRepository productRepository;
    private final AuditService auditService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    @Transactional
    public void scan() {
        List<InventoryBatchEntity> allBatches = batchRepository.findAll();

        for (InventoryBatchEntity batch : allBatches) {
            if (batch.getExpiryDate() == null || !"NORMAL".equals(batch.getStatus())) {
                continue;
            }
            long daysUntilExpiry = ChronoUnit.DAYS.between(LocalDate.now(), batch.getExpiryDate());

            if (daysUntilExpiry <= 0) {
                lockExpiredBatch(batch);
                createExpiryTask(batch, "EXPIRED", "ISOLATE");
            } else if (daysUntilExpiry <= 30) {
                lockNearExpiryBatch(batch);
                createExpiryTask(batch, "30_DAY", "ISOLATE");
            } else if (daysUntilExpiry <= 90) {
                createExpiryTask(batch, "90_DAY", "PROMOTION");
            }
        }

        auditService.log(getCurrentUsername(), "EXPIRY_SCAN", "INVENTORY", null,
                "效期扫描完成，检查批次: " + allBatches.size() + " 个", null);
    }

    @Override
    public List<ExpiryWarningResponse> getWarnings() {
        List<InventoryExpiryTaskEntity> tasks = expiryTaskRepository.findAll();
        return tasks.stream()
                .filter(t -> !"COMPLETED".equals(t.getStatus()))
                .map(t -> {
                    InventoryBatchEntity batch = batchRepository.findById(t.getBatchId()).orElse(null);
                    ExpiryWarningResponse resp = new ExpiryWarningResponse();
                    resp.setBatchId(t.getBatchId());
                    resp.setBatchNo(batch != null ? batch.getBatchNo() : null);
                    resp.setProductId(t.getProductId());
                    resp.setProductName(getProductName(t.getProductId()));
                    resp.setExpiryDate(t.getExpiryDate());
                    if (t.getExpiryDate() != null) {
                        resp.setDaysUntilExpiry(ChronoUnit.DAYS.between(LocalDate.now(), t.getExpiryDate()));
                    }
                    resp.setWarningLevel(t.getWarningLevel());
                    resp.setStatus(t.getStatus());
                    return resp;
                })
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void takeAction(Long batchId, ExpiryActionRequest req) {
        InventoryBatchEntity batch = batchRepository.findById(batchId)
                .orElseThrow(() -> BusinessException.notFound("批次", batchId));

        List<InventoryExpiryTaskEntity> tasks = expiryTaskRepository.findByBatchId(batchId);
        for (InventoryExpiryTaskEntity task : tasks) {
            if (!"COMPLETED".equals(task.getStatus())) {
                task.setActionType(req.getActionType());
                task.setStatus("COMPLETED");
                task.setCompletedAt(LocalDateTime.now());
                expiryTaskRepository.save(task);
            }
        }

        switch (req.getActionType()) {
            case "ISOLATE":
                batch.setStatus("QUARANTINED");
                createLock(batch, "EXPIRY", "效期到期隔离");
                break;
            case "SCRAP":
                batch.setStatus("LOCKED");
                batch.setAvailableQuantity(BigDecimal.ZERO);
                createLock(batch, "EXPIRY", "效期到期报废");
                break;
            case "RECALL":
                batch.setStatus("QUARANTINED");
                createLock(batch, "EXPIRY", "效期到期召回");
                break;
            case "PROMOTION":
                batch.setStatus("NORMAL");
                break;
            default:
                throw BusinessException.badRequest("未知处理类型: " + req.getActionType());
        }
        batchRepository.save(batch);

        auditService.log(getCurrentUsername(), "EXPIRY_ACTION", "BATCH",
                String.valueOf(batchId),
                "效期处理: " + req.getActionType() + ", " + req.getComment(), null);
    }

    private void lockExpiredBatch(InventoryBatchEntity batch) {
        batch.setStatus("LOCKED");
        batch.setLockedQuantity(batch.getAvailableQuantity());
        batch.setAvailableQuantity(BigDecimal.ZERO);
        batchRepository.save(batch);

        InventoryLockEntity lock = new InventoryLockEntity();
        lock.setBatchId(batch.getId());
        lock.setQuantity(batch.getQuantity());
        lock.setLockReason("已过期，自动锁定");
        lock.setLockType("EXPIRY");
        lock.setLockedBy("SYSTEM");
        lock.setLockedAt(LocalDateTime.now());
        lockRepository.save(lock);
    }

    private void lockNearExpiryBatch(InventoryBatchEntity batch) {
        batch.setStatus("LOCKED");
        batch.setLockedQuantity(batch.getAvailableQuantity());
        batch.setAvailableQuantity(BigDecimal.ZERO);
        batchRepository.save(batch);

        InventoryLockEntity lock = new InventoryLockEntity();
        lock.setBatchId(batch.getId());
        lock.setQuantity(batch.getQuantity());
        lock.setLockReason("效期不足30天，自动锁定");
        lock.setLockType("EXPIRY");
        lock.setLockedBy("SYSTEM");
        lock.setLockedAt(LocalDateTime.now());
        lockRepository.save(lock);
    }

    private void createLock(InventoryBatchEntity batch, String lockType, String reason) {
        InventoryLockEntity lock = new InventoryLockEntity();
        lock.setBatchId(batch.getId());
        lock.setQuantity(batch.getQuantity());
        lock.setLockReason(reason);
        lock.setLockType(lockType);
        lock.setLockedBy(getCurrentUsername());
        lock.setLockedAt(LocalDateTime.now());
        lockRepository.save(lock);
    }

    private void createExpiryTask(InventoryBatchEntity batch, String warningLevel, String actionType) {
        List<InventoryExpiryTaskEntity> existing = expiryTaskRepository.findByBatchId(batch.getId());
        boolean hasActive = existing.stream().anyMatch(t -> !"COMPLETED".equals(t.getStatus()));
        if (hasActive) return;

        InventoryExpiryTaskEntity task = new InventoryExpiryTaskEntity();
        task.setBatchId(batch.getId());
        task.setProductId(batch.getProductId());
        task.setExpiryDate(batch.getExpiryDate());
        task.setWarningLevel(warningLevel);
        task.setActionType(actionType);
        task.setStatus("PENDING");
        task.setCreatedAt(LocalDateTime.now());
        expiryTaskRepository.save(task);
    }

    private String getProductName(Long productId) {
        if (productId == null) return null;
        return productRepository.findById(productId)
                .map(ProductEntity::getName).orElse(null);
    }
}
