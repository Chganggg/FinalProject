package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.PurchaseEmergencyEventEntity;
import com.agrimanage.infrastructure.persistence.entity.PurchaseInspectionEntity;
import com.agrimanage.infrastructure.persistence.entity.PurchaseOrderEntity;
import com.agrimanage.infrastructure.persistence.entity.PurchasePlanEntity;
import com.agrimanage.infrastructure.persistence.entity.SupplierEntity;
import com.agrimanage.infrastructure.persistence.entity.SupplierQualificationEntity;
import com.agrimanage.infrastructure.persistence.repository.PurchaseEmergencyEventRepository;
import com.agrimanage.infrastructure.persistence.repository.PurchaseInspectionRepository;
import com.agrimanage.infrastructure.persistence.repository.PurchaseOrderRepository;
import com.agrimanage.infrastructure.persistence.repository.PurchasePlanRepository;
import com.agrimanage.infrastructure.persistence.repository.SupplierQualificationRepository;
import com.agrimanage.infrastructure.persistence.repository.SupplierRepository;
import com.agrimanage.interfaces.dto.EmergencyEventRequest;
import com.agrimanage.interfaces.dto.EmergencyEventResponse;
import com.agrimanage.interfaces.dto.PurchaseDashboardResponse;
import com.agrimanage.interfaces.service.SupplierQualificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SupplierQualificationServiceImpl implements SupplierQualificationService {

    private final PurchaseEmergencyEventRepository emergencyRepository;
    private final PurchasePlanRepository planRepository;
    private final PurchaseOrderRepository orderRepository;
    private final PurchaseInspectionRepository inspectionRepository;
    private final SupplierQualificationRepository qualificationRepository;
    private final SupplierRepository supplierRepository;

    private static final DateTimeFormatter EVENT_DATE_FMT =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Override
    @Transactional
    public EmergencyEventResponse createEmergency(EmergencyEventRequest req) {
        // Validate order exists if provided
        if (req.getOrderId() != null) {
            orderRepository.findById(req.getOrderId())
                    .orElseThrow(() -> BusinessException.notFound("采购订单", req.getOrderId()));
        }

        // Generate event_no: EM + yyyyMMddHHmmss
        String eventNo = "EM" + LocalDateTime.now().format(EVENT_DATE_FMT);

        PurchaseEmergencyEventEntity event = new PurchaseEmergencyEventEntity();
        event.setEventNo(eventNo);
        event.setOrderId(req.getOrderId());
        event.setReason(req.getReason());
        event.setIsRiskBatch(req.getIsRiskBatch() != null ? req.getIsRiskBatch() : false);
        event.setAlternativeSupplierId(req.getAlternativeSupplierId());
        event.setStatus("OPEN");
        event.setCreatedBy(getCurrentUsername());
        event.setCreatedAt(LocalDateTime.now());

        // v3 rule: risk batch → mark for special tracking
        if (Boolean.TRUE.equals(event.getIsRiskBatch())) {
            // Mark for special tracking — production would integrate with
            // tracking/monitoring system; here we set status to reflect risk
            event.setStatus("OPEN_RISK");
        }

        // v2/v3: validate alternative supplier qualification if provided
        if (req.getAlternativeSupplierId() != null) {
            SupplierEntity altSupplier = supplierRepository
                    .findById(req.getAlternativeSupplierId())
                    .orElseThrow(() -> BusinessException.notFound(
                            "备选供应商", req.getAlternativeSupplierId()));

            List<SupplierQualificationEntity> altQuals = qualificationRepository
                    .findBySupplierId(req.getAlternativeSupplierId());

            boolean hasValidQual = altQuals.stream()
                    .anyMatch(q -> "VALID".equals(q.getStatus())
                            && (q.getExpiryDate() == null
                            || q.getExpiryDate().isAfter(LocalDate.now())));

            if (!hasValidQual) {
                throw BusinessException.badRequest(
                        "备选供应商 " + altSupplier.getName() + " 无有效资质，无法作为应急备选");
            }
        }

        event = emergencyRepository.save(event);

        return toEventResponse(event);
    }

    @Override
    public PurchaseDashboardResponse getDashboard() {
        LocalDate today = LocalDate.now();

        // ---- Active plans count (DRAFT, SUBMITTED, PENDING, APPROVED) ----
        long activePlans = planRepository.findAll().stream()
                .filter(p -> !"CANCELLED".equals(p.getStatus())
                        && !"COMPLETED".equals(p.getStatus()))
                .count();

        // ---- Pending orders count ----
        long pendingOrders = orderRepository.findAll().stream()
                .filter(o -> "PENDING".equals(o.getStatus()))
                .count();

        // ---- Pending inspections count (result = PENDING) ----
        long pendingInspections = inspectionRepository.findAll().stream()
                .filter(i -> "PENDING".equals(i.getResult()))
                .count();

        // ---- Expiring qualifications count (within 90 days) ----
        LocalDate ninetyDaysFromNow = today.plusDays(90);
        long expiringQuals = qualificationRepository.findAll().stream()
                .filter(q -> q.getExpiryDate() != null
                        && q.getExpiryDate().isBefore(ninetyDaysFromNow)
                        && q.getExpiryDate().isAfter(today.minusDays(1))
                        && !"EXPIRED".equals(q.getStatus()))
                .count();

        // ---- Total purchase amount this period (current year) ----
        BigDecimal totalPurchaseAmount = orderRepository.findAll().stream()
                .filter(o -> o.getCreatedAt() != null
                        && o.getCreatedAt().getYear() == today.getYear())
                .map(PurchaseOrderEntity::getTotalAmount)
                .filter(amt -> amt != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // ---- Build response ----
        PurchaseDashboardResponse resp = new PurchaseDashboardResponse();
        resp.setActivePlans((int) activePlans);
        resp.setPendingOrders((int) pendingOrders);
        resp.setPendingInspections((int) pendingInspections);
        resp.setExpiringQualifications((int) expiringQuals);
        resp.setTotalPurchaseAmount(totalPurchaseAmount);

        // ---- Qualification expiry breakdown (v3 rule) ----
        // These are additional counts not in the standard DTO; production would
        // extend the DTO or return a richer dashboard object
        int expiry90 = 0, expiry30 = 0, expiry15 = 0, expiry7 = 0;
        for (SupplierQualificationEntity q : qualificationRepository.findAll()) {
            if (q.getExpiryDate() == null || "EXPIRED".equals(q.getStatus())) continue;
            long daysToExpiry = today.until(q.getExpiryDate()).getDays();
            if (daysToExpiry <= 7 && daysToExpiry >= 0) {
                expiry7++;
            } else if (daysToExpiry <= 15) {
                expiry15++;
            } else if (daysToExpiry <= 30) {
                expiry30++;
            } else if (daysToExpiry <= 90) {
                expiry90++;
            }
        }

        // Store the breakdown in the response (extended fields would be needed
        // in PurchaseDashboardResponse — for now, they are calculated and
        // could be used for alerting)
        logExpiryBreakdown(expiry90, expiry30, expiry15, expiry7);

        return resp;
    }

    // ------------------------------------------------------------ private

    private EmergencyEventResponse toEventResponse(PurchaseEmergencyEventEntity event) {
        EmergencyEventResponse r = new EmergencyEventResponse();
        r.setId(event.getId());
        r.setEventNo(event.getEventNo());
        r.setOrderId(event.getOrderId());
        r.setReason(event.getReason());
        r.setIsRiskBatch(event.getIsRiskBatch());
        r.setAlternativeSupplierId(event.getAlternativeSupplierId());
        r.setStatus(event.getStatus());
        r.setCreatedBy(event.getCreatedBy());
        r.setCreatedAt(event.getCreatedAt());
        return r;
    }

    private void logExpiryBreakdown(int expiry90, int expiry30,
                                     int expiry15, int expiry7) {
        // In production, this would feed into notification/alerts system
        if (expiry7 > 0) {
            System.err.println("[ALERT] " + expiry7 + " 项供应商资质将在7天内到期！");
        }
        if (expiry15 > 0) {
            System.err.println("[WARN] " + expiry15 + " 项供应商资质将在15天内到期");
        }
        if (expiry30 > 0) {
            System.err.println("[WARN] " + expiry30 + " 项供应商资质将在30天内到期");
        }
        System.out.println("[INFO] 资质到期统计: 90天=" + expiry90
                + ", 30天=" + expiry30
                + ", 15天=" + expiry15
                + ", 7天=" + expiry7);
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
