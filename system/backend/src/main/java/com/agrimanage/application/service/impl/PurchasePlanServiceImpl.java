package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.ApprovalFlowEntity;
import com.agrimanage.infrastructure.persistence.entity.ApprovalTaskEntity;
import com.agrimanage.infrastructure.persistence.entity.ProductEntity;
import com.agrimanage.infrastructure.persistence.entity.PurchasePlanEntity;
import com.agrimanage.infrastructure.persistence.entity.PurchasePlanItemEntity;
import com.agrimanage.infrastructure.persistence.repository.ApprovalFlowRepository;
import com.agrimanage.infrastructure.persistence.repository.ApprovalTaskRepository;
import com.agrimanage.infrastructure.persistence.repository.ProductRepository;
import com.agrimanage.infrastructure.persistence.repository.PurchasePlanItemRepository;
import com.agrimanage.infrastructure.persistence.repository.PurchasePlanRepository;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PlanItemRequest;
import com.agrimanage.interfaces.dto.PlanItemResponse;
import com.agrimanage.interfaces.dto.PurchasePlanRequest;
import com.agrimanage.interfaces.dto.PurchasePlanResponse;
import com.agrimanage.interfaces.service.PurchasePlanService;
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
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PurchasePlanServiceImpl implements PurchasePlanService {

    private final PurchasePlanRepository planRepository;
    private final PurchasePlanItemRepository itemRepository;
    private final ProductRepository productRepository;
    private final ApprovalFlowRepository approvalFlowRepository;
    private final ApprovalTaskRepository approvalTaskRepository;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Override
    @Transactional
    public PurchasePlanResponse create(PurchasePlanRequest req) {
        LocalDate now = LocalDate.now();
        LocalDate minFarmingDate = now.plusDays(90);

        // ---- Validate farming_start_date ----
        if (req.getFarmingStartDate() == null) {
            throw BusinessException.badRequest("农时开始日期不能为空");
        }
        if (req.getFarmingStartDate().isBefore(now)) {
            throw BusinessException.badRequest("农时开始日期不能早于当前日期");
        }

        // v2/v3: 农时需提前90天; 不足90天仍允许但记录警告
        if (req.getFarmingStartDate().isBefore(minFarmingDate)) {
            // production would send notification here
        }

        // approval_deadline = farming_start_date - 30 days
        LocalDate approvalDeadline = req.getFarmingStartDate().minusDays(30);
        if (approvalDeadline.isBefore(now)) {
            throw BusinessException.badRequest(
                    "审批截止日期已过（" + approvalDeadline + "），农时开始日期距当前不足30天");
        }

        // generate planNo: PP + yyyyMMdd + seq
        String datePart = now.format(DATE_FMT);
        String planNo = generatePlanNo(datePart);

        // calculate total_amount
        BigDecimal totalAmount = BigDecimal.ZERO;
        List<PurchasePlanItemEntity> items = new ArrayList<>();

        for (PlanItemRequest ir : req.getItems()) {
            ProductEntity product = productRepository.findById(ir.getProductId())
                    .orElseThrow(() -> BusinessException.notFound("产品", ir.getProductId()));

            BigDecimal unitPrice = ir.getEstimatedUnitPrice() != null
                    ? ir.getEstimatedUnitPrice()
                    : (product.getDefaultPrice() != null ? product.getDefaultPrice() : BigDecimal.ZERO);

            BigDecimal estimatedTotal = ir.getPlannedQuantity().multiply(unitPrice);
            totalAmount = totalAmount.add(estimatedTotal);

            PurchasePlanItemEntity item = new PurchasePlanItemEntity();
            item.setProductId(ir.getProductId());
            item.setPlannedQuantity(ir.getPlannedQuantity());
            item.setEstimatedUnitPrice(unitPrice);
            item.setEstimatedTotal(estimatedTotal);
            items.add(item);
        }

        String currentUser = getCurrentUsername();

        PurchasePlanEntity plan = new PurchasePlanEntity();
        plan.setPlanNo(planNo);
        plan.setTitle(req.getTitle());
        plan.setSeasonType(req.getSeasonType());
        plan.setPlanYear(req.getPlanYear());
        plan.setFarmingStartDate(req.getFarmingStartDate());
        plan.setPlanStartDate(now);
        plan.setApprovalDeadline(approvalDeadline);
        plan.setTotalAmount(totalAmount);
        plan.setStatus("DRAFT");
        plan.setCreatedBy(currentUser);
        plan.setCreatedAt(LocalDateTime.now());

        plan = planRepository.save(plan);

        for (PurchasePlanItemEntity item : items) {
            item.setPlanId(plan.getId());
        }
        itemRepository.saveAll(items);

        return toResponse(plan, items);
    }

    @Override
    public PageResponse<PurchasePlanResponse> list(int page, int size) {
        Page<PurchasePlanEntity> planPage = planRepository.findAll(
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));

        List<PurchasePlanResponse> content = planPage.getContent().stream()
                .map(p -> toResponse(p, itemRepository.findByPlanId(p.getId())))
                .collect(Collectors.toList());

        PageResponse<PurchasePlanResponse> resp = new PageResponse<>();
        resp.setContent(content);
        resp.setPage(page);
        resp.setSize(size);
        resp.setTotalElements(planPage.getTotalElements());
        resp.setTotalPages(planPage.getTotalPages());
        return resp;
    }

    @Override
    public PurchasePlanResponse getById(Long id) {
        PurchasePlanEntity plan = planRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("采购计划", id));
        return toResponse(plan, itemRepository.findByPlanId(plan.getId()));
    }

    @Override
    @Transactional
    public void submit(Long id) {
        PurchasePlanEntity plan = planRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("采购计划", id));
        if (!"DRAFT".equals(plan.getStatus())) {
            throw BusinessException.badRequest("只有草稿状态的计划才能提交，当前状态: " + plan.getStatus());
        }
        plan.setStatus("SUBMITTED");
        planRepository.save(plan);
    }

    @Override
    @Transactional
    public void approveRequest(Long id) {
        PurchasePlanEntity plan = planRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("采购计划", id));
        if (!"SUBMITTED".equals(plan.getStatus())
                && !"DRAFT".equals(plan.getStatus())
                && !"PENDING".equals(plan.getStatus())) {
            throw BusinessException.badRequest(
                    "只有已提交或草稿状态的计划才能发起审批，当前状态: " + plan.getStatus());
        }

        String currentUser = getCurrentUsername();

        ApprovalFlowEntity flow = new ApprovalFlowEntity();
        flow.setBusinessType("PURCHASE_PLAN");
        flow.setBusinessId(String.valueOf(plan.getId()));
        flow.setTitle("采购计划审批: " + plan.getPlanNo() + " - " + plan.getTitle());
        flow.setDescription("计划编号: " + plan.getPlanNo()
                + "，金额: " + plan.getTotalAmount()
                + "，农时: " + plan.getFarmingStartDate()
                + "，审批截止: " + plan.getApprovalDeadline());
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

        plan.setStatus("APPROVED");
        planRepository.save(plan);
    }

    // ------------------------------------------------------------ private

    private String generatePlanNo(String datePart) {
        String prefix = "PP" + datePart;
        int maxSeq = 0;
        for (PurchasePlanEntity p : planRepository.findAll()) {
            String no = p.getPlanNo();
            if (no != null && no.startsWith(prefix)) {
                try {
                    int seq = Integer.parseInt(no.substring(prefix.length()));
                    if (seq > maxSeq) maxSeq = seq;
                } catch (NumberFormatException ignored) { /* skip */ }
            }
        }
        return prefix + String.format("%04d", maxSeq + 1);
    }

    private PurchasePlanResponse toResponse(PurchasePlanEntity plan,
                                             List<PurchasePlanItemEntity> items) {
        PurchasePlanResponse r = new PurchasePlanResponse();
        r.setId(plan.getId());
        r.setPlanNo(plan.getPlanNo());
        r.setTitle(plan.getTitle());
        r.setSeasonType(plan.getSeasonType());
        r.setPlanYear(plan.getPlanYear());
        r.setFarmingStartDate(plan.getFarmingStartDate());
        r.setPlanStartDate(plan.getPlanStartDate());
        r.setApprovalDeadline(plan.getApprovalDeadline());
        r.setTotalAmount(plan.getTotalAmount());
        r.setStatus(plan.getStatus());
        r.setCreatedBy(plan.getCreatedBy());
        r.setCreatedAt(plan.getCreatedAt());

        r.setItems(items.stream().map(item -> {
            PlanItemResponse ir = new PlanItemResponse();
            ir.setId(item.getId());
            ir.setProductId(item.getProductId());
            ir.setPlannedQuantity(item.getPlannedQuantity());
            ir.setEstimatedUnitPrice(item.getEstimatedUnitPrice());
            ir.setEstimatedTotal(item.getEstimatedTotal());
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
