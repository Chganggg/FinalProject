package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.ApprovalFlowEntity;
import com.agrimanage.infrastructure.persistence.entity.ApprovalTaskEntity;
import com.agrimanage.infrastructure.persistence.entity.ProductEntity;
import com.agrimanage.infrastructure.persistence.entity.PurchaseBatchEntity;
import com.agrimanage.infrastructure.persistence.entity.PurchaseEmergencyEventEntity;
import com.agrimanage.infrastructure.persistence.entity.PurchaseInspectionEntity;
import com.agrimanage.infrastructure.persistence.entity.PurchaseOrderEntity;
import com.agrimanage.infrastructure.persistence.entity.PurchaseOrderItemEntity;
import com.agrimanage.infrastructure.persistence.repository.ApprovalFlowRepository;
import com.agrimanage.infrastructure.persistence.repository.ApprovalTaskRepository;
import com.agrimanage.infrastructure.persistence.repository.ProductRepository;
import com.agrimanage.infrastructure.persistence.repository.PurchaseBatchRepository;
import com.agrimanage.infrastructure.persistence.repository.PurchaseEmergencyEventRepository;
import com.agrimanage.infrastructure.persistence.repository.PurchaseInspectionRepository;
import com.agrimanage.infrastructure.persistence.repository.PurchaseOrderItemRepository;
import com.agrimanage.infrastructure.persistence.repository.PurchaseOrderRepository;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.InspectionDecisionRequest;
import com.agrimanage.interfaces.dto.InspectionRequest;
import com.agrimanage.interfaces.dto.InspectionResponse;
import com.agrimanage.interfaces.service.InspectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InspectionServiceImpl implements InspectionService {

    private final PurchaseInspectionRepository inspectionRepository;
    private final PurchaseOrderRepository orderRepository;
    private final PurchaseOrderItemRepository itemRepository;
    private final PurchaseBatchRepository batchRepository;
    private final ProductRepository productRepository;
    private final PurchaseEmergencyEventRepository emergencyRepository;
    private final ApprovalFlowRepository approvalFlowRepository;
    private final ApprovalTaskRepository approvalTaskRepository;

    private static final DateTimeFormatter INSP_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final BigDecimal DEFECT_THRESHOLD = new BigDecimal("20000");

    @Override
    @Transactional
    public InspectionResponse create(InspectionRequest req) {
        // Validate order exists
        PurchaseOrderEntity order = orderRepository.findById(req.getOrderId())
                .orElseThrow(() -> BusinessException.notFound("采购订单", req.getOrderId()));

        // Validate batch if provided
        if (req.getBatchId() != null) {
            PurchaseBatchEntity batch = batchRepository.findById(req.getBatchId())
                    .orElseThrow(() -> BusinessException.notFound("收货批次", req.getBatchId()));
            if (!batch.getOrderId().equals(req.getOrderId())) {
                throw BusinessException.badRequest("批次不属于该订单");
            }
        }

        // Generate inspection_no: QI + yyyyMMdd + seq
        String datePart = LocalDate.now().format(INSP_DATE_FMT);
        String inspectionNo = generateInspectionNo(datePart);

        PurchaseInspectionEntity inspection = new PurchaseInspectionEntity();
        inspection.setInspectionNo(inspectionNo);
        inspection.setOrderId(req.getOrderId());
        inspection.setBatchId(req.getBatchId());
        inspection.setInspector(req.getInspector());
        inspection.setInspectionDate(req.getInspectionDate() != null
                ? req.getInspectionDate().atStartOfDay()
                : LocalDateTime.now());
        inspection.setResult("PENDING");
        inspection.setCreatedAt(LocalDateTime.now());

        inspection = inspectionRepository.save(inspection);

        return toResponse(inspection);
    }

    @Override
    public PageResponse<InspectionResponse> list(int page, int size) {
        Page<PurchaseInspectionEntity> inspPage = inspectionRepository.findAll(
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));

        List<InspectionResponse> content = inspPage.getContent().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());

        PageResponse<InspectionResponse> resp = new PageResponse<>();
        resp.setContent(content);
        resp.setPage(page);
        resp.setSize(size);
        resp.setTotalElements(inspPage.getTotalElements());
        resp.setTotalPages(inspPage.getTotalPages());
        return resp;
    }

    @Override
    @Transactional
    public void pass(Long id) {
        PurchaseInspectionEntity inspection = inspectionRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("检验记录", id));

        if (!"PENDING".equals(inspection.getResult())) {
            throw BusinessException.badRequest("该检验记录已处理，当前结果: " + inspection.getResult());
        }

        inspection.setResult("PASS");
        inspectionRepository.save(inspection);

        // Update batch inspection_status
        if (inspection.getBatchId() != null) {
            batchRepository.findById(inspection.getBatchId()).ifPresent(batch -> {
                batch.setInspectionStatus("PASSED");
                batchRepository.save(batch);
            });
        }

        // v3 rule: if pesticide product, validate toxicity
        checkToxicityIfPesticide(inspection.getOrderId());
    }

    @Override
    @Transactional
    public void reject(Long id, InspectionDecisionRequest req) {
        PurchaseInspectionEntity inspection = inspectionRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("检验记录", id));

        if (!"PENDING".equals(inspection.getResult())) {
            throw BusinessException.badRequest("该检验记录已处理，当前结果: " + inspection.getResult());
        }

        inspection.setResult("REJECT");
        inspection.setDefectQuantity(req.getDefectQuantity());
        inspection.setDefectDescription(req.getDefectDescription());
        inspectionRepository.save(inspection);

        // Update batch
        if (inspection.getBatchId() != null) {
            batchRepository.findById(inspection.getBatchId()).ifPresent(batch -> {
                batch.setInspectionStatus("REJECTED");
                batchRepository.save(batch);
            });
        }

        // v2/v3: create emergency event if entire batch rejected or defect > 20,000
        boolean entireBatchRejected = inspection.getBatchId() != null;
        boolean defectExceedsThreshold = req.getDefectQuantity() != null
                && req.getDefectQuantity().compareTo(DEFECT_THRESHOLD) > 0;

        if (entireBatchRejected || defectExceedsThreshold) {
            createEmergencyEvent(inspection, req);
        }
    }

    @Override
    @Transactional
    public void concessionAccept(Long id) {
        PurchaseInspectionEntity inspection = inspectionRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("检验记录", id));

        if (!"PENDING".equals(inspection.getResult())) {
            throw BusinessException.badRequest("该检验记录已处理，当前结果: " + inspection.getResult());
        }

        inspection.setResult("CONCESSION");
        inspectionRepository.save(inspection);

        // Update batch
        if (inspection.getBatchId() != null) {
            batchRepository.findById(inspection.getBatchId()).ifPresent(batch -> {
                batch.setInspectionStatus("CONCESSION");
                batchRepository.save(batch);
            });
        }

        // Create approval for concession acceptance
        createConcessionApproval(inspection);
    }

    // ------------------------------------------------------------ private

    private String generateInspectionNo(String datePart) {
        String prefix = "QI" + datePart;
        int maxSeq = 0;
        for (PurchaseInspectionEntity insp : inspectionRepository.findAll()) {
            String no = insp.getInspectionNo();
            if (no != null && no.startsWith(prefix)) {
                try {
                    int seq = Integer.parseInt(no.substring(prefix.length()));
                    if (seq > maxSeq) maxSeq = seq;
                } catch (NumberFormatException ignored) { /* skip */ }
            }
        }
        return prefix + String.format("%04d", maxSeq + 1);
    }

    private void checkToxicityIfPesticide(Long orderId) {
        // Check if order items include pesticide products
        List<PurchaseOrderItemEntity> items = itemRepository.findByOrderId(orderId);
        for (PurchaseOrderItemEntity item : items) {
            try {
                ProductEntity product = productRepository.findById(item.getProductId()).orElse(null);
                if (product != null && product.getToxicityLevel() != null
                        && !"NONE".equals(product.getToxicityLevel())) {
                    // Pesticide product with toxicity — log for traceability
                    // Production would integrate with PesticideTraceService here
                    System.out.println("[INFO] 农药产品检验通过: " + product.getName()
                            + "，毒性等级: " + product.getToxicityLevel()
                            + "，检验批次需纳入追溯体系");
                }
            } catch (Exception ignored) { /* best-effort */ }
        }
    }

    private void createEmergencyEvent(PurchaseInspectionEntity inspection,
                                       InspectionDecisionRequest req) {
        String eventNo = "EM" + LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));

        PurchaseEmergencyEventEntity event = new PurchaseEmergencyEventEntity();
        event.setEventNo(eventNo);
        event.setOrderId(inspection.getOrderId());
        event.setReason("质检拒收: " + inspection.getInspectionNo()
                + "，缺陷数量: " + req.getDefectQuantity()
                + "，描述: " + req.getDefectDescription());
        event.setIsRiskBatch(true);
        event.setStatus("OPEN");
        event.setCreatedBy(getCurrentUsername());
        event.setCreatedAt(LocalDateTime.now());
        emergencyRepository.save(event);

        // Create approval flow for 上报高层
        ApprovalFlowEntity flow = new ApprovalFlowEntity();
        flow.setBusinessType("PURCHASE_EXCEPTION");
        flow.setBusinessId(String.valueOf(inspection.getOrderId()));
        flow.setTitle("质检拒收紧急事件: " + eventNo);
        flow.setDescription("检验编号: " + inspection.getInspectionNo()
                + "，缺陷数量: " + req.getDefectQuantity()
                + "，缺陷描述: " + req.getDefectDescription()
                + "，需上报高层处理");
        flow.setRequestor(getCurrentUsername());
        flow.setStatus("PENDING");
        flow.setCurrentStep(0);
        flow.setTotalSteps(1);
        flow.setCreatedAt(LocalDateTime.now());
        flow.setUpdatedAt(LocalDateTime.now());
        flow = approvalFlowRepository.save(flow);

        ApprovalTaskEntity task = new ApprovalTaskEntity();
        task.setFlowId(flow.getId());
        task.setStepOrder(1);
        task.setStatus("PENDING");
        task.setCreatedAt(LocalDateTime.now());
        approvalTaskRepository.save(task);
    }

    private void createConcessionApproval(PurchaseInspectionEntity inspection) {
        String currentUser = getCurrentUsername();

        ApprovalFlowEntity flow = new ApprovalFlowEntity();
        flow.setBusinessType("PURCHASE_EXCEPTION");
        flow.setBusinessId(String.valueOf(inspection.getOrderId()));
        flow.setTitle("让步接收审批: " + inspection.getInspectionNo());
        flow.setDescription("检验编号: " + inspection.getInspectionNo()
                + "，检验员: " + inspection.getInspector()
                + "，缺陷描述: " + inspection.getDefectDescription()
                + "，缺陷数量: " + inspection.getDefectQuantity());
        flow.setRequestor(currentUser);
        flow.setStatus("PENDING");
        flow.setCurrentStep(0);
        flow.setTotalSteps(1);
        flow.setCreatedAt(LocalDateTime.now());
        flow.setUpdatedAt(LocalDateTime.now());
        flow = approvalFlowRepository.save(flow);

        ApprovalTaskEntity task = new ApprovalTaskEntity();
        task.setFlowId(flow.getId());
        task.setStepOrder(1);
        task.setStatus("PENDING");
        task.setCreatedAt(LocalDateTime.now());
        approvalTaskRepository.save(task);
    }

    private InspectionResponse toResponse(PurchaseInspectionEntity inspection) {
        InspectionResponse r = new InspectionResponse();
        r.setId(inspection.getId());
        r.setInspectionNo(inspection.getInspectionNo());
        r.setOrderId(inspection.getOrderId());
        if (inspection.getOrderId() != null) {
            try {
                orderRepository.findById(inspection.getOrderId())
                        .ifPresent(o -> r.setOrderNo(o.getOrderNo()));
            } catch (Exception ignored) { /* best-effort */ }
        }
        r.setBatchId(inspection.getBatchId());
        r.setInspector(inspection.getInspector());
        r.setInspectionDate(inspection.getInspectionDate() != null
                ? inspection.getInspectionDate().toLocalDate() : null);
        r.setResult(inspection.getResult());
        r.setDefectQuantity(inspection.getDefectQuantity());
        r.setDefectDescription(inspection.getDefectDescription());
        r.setCreatedAt(inspection.getCreatedAt());

        // Resolve batchNo
        if (inspection.getBatchId() != null) {
            try {
                batchRepository.findById(inspection.getBatchId())
                        .ifPresent(b -> r.setBatchNo(b.getBatchNo()));
            } catch (Exception ignored) { /* best-effort */ }
        }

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
