package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.InventoryBatchEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryCheckResultEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryCheckTaskEntity;
import com.agrimanage.infrastructure.persistence.entity.InventoryMovementEntity;
import com.agrimanage.infrastructure.persistence.entity.ProductEntity;
import com.agrimanage.infrastructure.persistence.entity.WarehouseEntity;
import com.agrimanage.infrastructure.persistence.repository.InventoryBatchRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryCheckResultRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryCheckTaskRepository;
import com.agrimanage.infrastructure.persistence.repository.InventoryMovementRepository;
import com.agrimanage.infrastructure.persistence.repository.ProductRepository;
import com.agrimanage.infrastructure.persistence.repository.WarehouseRepository;
import com.agrimanage.interfaces.dto.ApprovalActionRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.CheckResultRequest;
import com.agrimanage.interfaces.dto.CheckResultResponse;
import com.agrimanage.interfaces.dto.StockCheckRequest;
import com.agrimanage.interfaces.dto.StockCheckResponse;
import com.agrimanage.interfaces.service.StockCheckService;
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
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class StockCheckServiceImpl implements StockCheckService {

    private static final BigDecimal DIFF_BAG_THRESHOLD = new BigDecimal("10");
    private static final BigDecimal DIFF_AMOUNT_THRESHOLD = new BigDecimal("500");
    private static final String TASK_NO_PREFIX = "CK";

    private final InventoryCheckTaskRepository taskRepository;
    private final InventoryCheckResultRepository resultRepository;
    private final InventoryBatchRepository batchRepository;
    private final InventoryMovementRepository movementRepository;
    private final ProductRepository productRepository;
    private final WarehouseRepository warehouseRepository;

    @Override
    @Transactional
    public StockCheckResponse createTask(StockCheckRequest req) {
        log.info("Creating stock check task for warehouse {} by {}", req.getWarehouseId(), getCurrentUsername());

        // Generate task_no: "CK" + yyyyMMdd + seq
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long todayCount = taskRepository.findAll().stream()
                .filter(t -> t.getTaskNo() != null && t.getTaskNo().startsWith(TASK_NO_PREFIX + datePart))
                .count();
        String taskNo = TASK_NO_PREFIX + datePart + String.format("%03d", todayCount + 1);

        InventoryCheckTaskEntity task = new InventoryCheckTaskEntity();
        task.setTaskNo(taskNo);
        task.setWarehouseId(req.getWarehouseId());
        task.setStatus("IN_PROGRESS");
        task.setCreatedBy(getCurrentUsername());
        task.setStartedAt(LocalDateTime.now());
        task.setCreatedAt(LocalDateTime.now());

        task = taskRepository.save(task);

        log.info("Stock check task created: {}", taskNo);
        return toResponse(task);
    }

    @Override
    public PageResponse<StockCheckResponse> list(int page, int size) {
        Page<InventoryCheckTaskEntity> taskPage = taskRepository.findAll(PageRequest.of(page, size));

        List<StockCheckResponse> content = taskPage.getContent().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());

        return new PageResponse<>(content, page, size,
                taskPage.getTotalElements(), taskPage.getTotalPages());
    }

    @Override
    public StockCheckResponse getById(Long id) {
        InventoryCheckTaskEntity task = taskRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("盘点任务", id));
        return toResponse(task);
    }

    @Override
    @Transactional
    public void addResults(Long taskId, List<CheckResultRequest> reqs) {
        log.info("Adding {} check results to task {}", reqs.size(), taskId);

        InventoryCheckTaskEntity task = taskRepository.findById(taskId)
                .orElseThrow(() -> BusinessException.notFound("盘点任务", taskId));

        if (!"IN_PROGRESS".equals(task.getStatus())) {
            throw BusinessException.badRequest("盘点任务状态不是进行中，无法添加结果");
        }

        for (CheckResultRequest req : reqs) {
            InventoryBatchEntity batch = batchRepository.findById(req.getBatchId())
                    .orElseThrow(() -> BusinessException.notFound("批次", req.getBatchId()));

            BigDecimal bookQuantity = batch.getQuantity() != null ? batch.getQuantity() : BigDecimal.ZERO;
            BigDecimal actualQuantity = req.getActualQuantity() != null ? req.getActualQuantity() : BigDecimal.ZERO;
            BigDecimal difference = actualQuantity.subtract(bookQuantity);

            // Calculate diff amount: |diff| * unit_price
            BigDecimal diffAbs = difference.abs();
            BigDecimal diffAmount = diffAbs.multiply(
                    batch.getUnitPrice() != null ? batch.getUnitPrice() : BigDecimal.ZERO);

            String status;
            // v3 rule: 盘点差异>=10袋或>=500元必须审批
            if (diffAbs.compareTo(DIFF_BAG_THRESHOLD) >= 0
                    || diffAmount.compareTo(DIFF_AMOUNT_THRESHOLD) >= 0) {
                status = "NEEDS_APPROVAL";
                log.warn("Check result for batch {} needs approval: diff={} bags, diffAmount={}元",
                        batch.getBatchNo(), diffAbs, diffAmount);
            } else {
                status = "NORMAL";
            }

            InventoryCheckResultEntity result = new InventoryCheckResultEntity();
            result.setTaskId(taskId);
            result.setProductId(req.getProductId());
            result.setBatchId(req.getBatchId());
            result.setBookQuantity(bookQuantity);
            result.setActualQuantity(actualQuantity);
            result.setDifference(difference);
            result.setDifferenceReason(req.getDifferenceReason());
            result.setStatus(status);

            resultRepository.save(result);
        }
    }

    @Override
    @Transactional
    public void complete(Long taskId) {
        log.info("Completing stock check task {}", taskId);

        InventoryCheckTaskEntity task = taskRepository.findById(taskId)
                .orElseThrow(() -> BusinessException.notFound("盘点任务", taskId));

        if (!"IN_PROGRESS".equals(task.getStatus())) {
            throw BusinessException.badRequest("盘点任务状态不是进行中，无法完成");
        }

        List<InventoryCheckResultEntity> results = resultRepository.findByTaskId(taskId);

        if (results.isEmpty()) {
            throw BusinessException.badRequest("盘点任务没有结果，无法完成");
        }

        // Check if any result needs approval
        boolean hasApprovalNeeded = results.stream()
                .anyMatch(r -> "NEEDS_APPROVAL".equals(r.getStatus()));

        if (hasApprovalNeeded) {
            // v3 rule: set task status to DIFF_APPROVAL
            task.setStatus("DIFF_APPROVAL");
            log.info("Task {} has results needing approval, status set to DIFF_APPROVAL", taskId);
        } else {
            // Complete and adjust inventory if diffs exist
            task.setStatus("COMPLETED");
            task.setCompletedAt(LocalDateTime.now());

            // For each result with a difference, adjust inventory and create movement records
            for (InventoryCheckResultEntity result : results) {
                if (result.getDifference() != null
                        && result.getDifference().compareTo(BigDecimal.ZERO) != 0) {
                    adjustInventoryAndCreateMovement(result);
                    result.setStatus("ADJUSTED");
                    resultRepository.save(result);
                }
            }

            log.info("Task {} completed successfully", taskId);
        }

        taskRepository.save(task);
    }

    @Override
    @Transactional
    public void diffApproval(Long taskId, ApprovalActionRequest req) {
        log.info("Processing diff approval for task {} by {}", taskId, getCurrentUsername());

        InventoryCheckTaskEntity task = taskRepository.findById(taskId)
                .orElseThrow(() -> BusinessException.notFound("盘点任务", taskId));

        if (!"DIFF_APPROVAL".equals(task.getStatus())) {
            throw BusinessException.badRequest("盘点任务状态不是差异审批中，无法处理审批");
        }

        List<InventoryCheckResultEntity> results = resultRepository.findByTaskId(taskId);

        // Process the approval: adjust all results with differences
        for (InventoryCheckResultEntity result : results) {
            if (result.getDifference() != null
                    && result.getDifference().compareTo(BigDecimal.ZERO) != 0) {
                adjustInventoryAndCreateMovement(result);
                result.setStatus("ADJUSTED");
                resultRepository.save(result);
            }
        }

        // Complete the task
        task.setStatus("COMPLETED");
        task.setCompletedAt(LocalDateTime.now());
        taskRepository.save(task);

        log.info("Diff approval processed and task {} completed", taskId);
    }

    private void adjustInventoryAndCreateMovement(InventoryCheckResultEntity result) {
        InventoryBatchEntity batch = batchRepository.findById(result.getBatchId())
                .orElseThrow(() -> BusinessException.notFound("批次", result.getBatchId()));

        BigDecimal diff = result.getDifference();

        // Adjust the batch quantity
        BigDecimal newQuantity = batch.getQuantity().add(diff);
        BigDecimal newAvailable = (batch.getAvailableQuantity() != null
                ? batch.getAvailableQuantity() : BigDecimal.ZERO).add(diff);

        batch.setQuantity(newQuantity.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : newQuantity);
        batch.setAvailableQuantity(newAvailable.compareTo(BigDecimal.ZERO) < 0
                ? BigDecimal.ZERO : newAvailable);
        batch.setUpdatedAt(LocalDateTime.now());
        batchRepository.save(batch);

        // Create movement record
        InventoryMovementEntity movement = new InventoryMovementEntity();
        movement.setBatchId(result.getBatchId());
        movement.setProductId(result.getProductId());
        movement.setMovementType(diff.compareTo(BigDecimal.ZERO) > 0 ? "CHECK_IN" : "CHECK_OUT");
        movement.setQuantity(diff.abs());
        movement.setReferenceType("STOCK_CHECK");
        movement.setReferenceId(String.valueOf(result.getTaskId()));
        movement.setOperator(getCurrentUsername());
        movement.setCreatedAt(LocalDateTime.now());
        movementRepository.save(movement);

        log.info("Inventory adjusted for batch {}: diff={}, new qty={}, new available={}",
                batch.getBatchNo(), diff, batch.getQuantity(), batch.getAvailableQuantity());
    }

    private StockCheckResponse toResponse(InventoryCheckTaskEntity task) {
        StockCheckResponse response = new StockCheckResponse();
        response.setId(task.getId());
        response.setTaskNo(task.getTaskNo());
        response.setWarehouseId(task.getWarehouseId());

        // Get warehouse name
        if (task.getWarehouseId() != null) {
            warehouseRepository.findById(task.getWarehouseId())
                    .ifPresent(w -> response.setWarehouseName(w.getName()));
        }

        response.setStatus(task.getStatus());
        response.setCreatedBy(task.getCreatedBy());
        response.setStartedAt(task.getStartedAt());
        response.setCompletedAt(task.getCompletedAt());
        response.setCreatedAt(task.getCreatedAt());

        // Load results
        List<InventoryCheckResultEntity> results = resultRepository.findByTaskId(task.getId());
        List<CheckResultResponse> resultResponses = results.stream().map(r -> {
            CheckResultResponse cr = new CheckResultResponse();
            cr.setProductId(r.getProductId());
            cr.setBatchId(r.getBatchId());
            cr.setBookQuantity(r.getBookQuantity());
            cr.setActualQuantity(r.getActualQuantity());
            cr.setDifference(r.getDifference());
            cr.setDifferenceReason(r.getDifferenceReason());
            cr.setStatus(r.getStatus());

            // Get product name and batch no
            if (r.getProductId() != null) {
                productRepository.findById(r.getProductId())
                        .ifPresent(p -> cr.setProductName(p.getName()));
            }
            if (r.getBatchId() != null) {
                batchRepository.findById(r.getBatchId())
                        .ifPresent(b -> cr.setBatchNo(b.getBatchNo()));
            }
            return cr;
        }).collect(Collectors.toList());

        response.setResults(resultResponses);
        return response;
    }

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
