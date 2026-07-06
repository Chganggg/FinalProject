package com.agrimanage.application;

import com.agrimanage.infrastructure.persistence.entity.ProductEntity;
import com.agrimanage.infrastructure.persistence.entity.SupplierQualificationEntity;
import com.agrimanage.interfaces.dto.*;
import com.agrimanage.interfaces.service.PurchaseOrderService;
import com.agrimanage.interfaces.service.PurchasePlanService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Transactional
class PurchaseServiceTest extends BaseServiceTest {

    @Autowired
    private PurchasePlanService purchasePlanService;

    @Autowired
    private PurchaseOrderService purchaseOrderService;

    @Test
    @DisplayName("创建农时采购计划 - 提前90天")
    void testCreatePurchasePlan() {
        PurchasePlanRequest request = new PurchasePlanRequest();
        request.setTitle("2026年春耕采购计划");
        request.setSeasonType("SPRING");
        request.setPlanYear(2026);
        request.setFarmingStartDate(LocalDate.now().plusDays(100)); // > 90 days

        PlanItemRequest item = new PlanItemRequest();
        item.setProductId(testProduct.getId());
        item.setPlannedQuantity(new BigDecimal("500"));
        item.setEstimatedUnitPrice(new BigDecimal("170.00"));
        request.setItems(List.of(item));

        PurchasePlanResponse response = purchasePlanService.create(request);
        assertNotNull(response);
        assertNotNull(response.getPlanNo());
        assertEquals("DRAFT", response.getStatus());
    }

    @Test
    @DisplayName("采购计划页面审批通过后可创建采购订单")
    void testApproveRequestMarksPlanApprovedForDemoOrderFlow() {
        PurchasePlanRequest planRequest = new PurchasePlanRequest();
        planRequest.setTitle("2026年春耕采购计划");
        planRequest.setSeasonType("SPRING");
        planRequest.setPlanYear(2026);
        planRequest.setFarmingStartDate(LocalDate.now().plusDays(100));

        PlanItemRequest planItem = new PlanItemRequest();
        planItem.setProductId(testProduct.getId());
        planItem.setPlannedQuantity(new BigDecimal("100"));
        planItem.setEstimatedUnitPrice(new BigDecimal("170.00"));
        planRequest.setItems(List.of(planItem));

        PurchasePlanResponse plan = purchasePlanService.create(planRequest);
        purchasePlanService.approveRequest(plan.getId());
        PurchasePlanResponse approved = purchasePlanService.getById(plan.getId());

        assertEquals("APPROVED", approved.getStatus());

        SupplierQualificationEntity qual = new SupplierQualificationEntity();
        qual.setSupplierId(testSupplier.getId());
        qual.setQualType("BUSINESS_LICENSE");
        qual.setQualNumber("QL-VALID-001");
        qual.setIssueDate(LocalDate.now().minusDays(30));
        qual.setExpiryDate(LocalDate.now().plusYears(1));
        qual.setStatus("VALID");
        qualificationRepository.save(qual);

        PurchaseOrderRequest orderRequest = new PurchaseOrderRequest();
        orderRequest.setPlanId(plan.getId());
        orderRequest.setSupplierId(testSupplier.getId());
        orderRequest.setWarehouseId(testWarehouse.getId());

        OrderItemRequest item = new OrderItemRequest();
        item.setProductId(testProduct.getId());
        item.setQuantity(new BigDecimal("20"));
        item.setUnitPrice(new BigDecimal("170.00"));
        orderRequest.setItems(List.of(item));

        PurchaseOrderResponse order = purchaseOrderService.create(orderRequest);
        assertNotNull(order.getOrderNo());
    }

    @Test
    @DisplayName("采购计划 - 农时不足90天警告")
    void testPurchasePlanShortNotice() {
        PurchasePlanRequest request = new PurchasePlanRequest();
        request.setTitle("紧急采购计划");
        request.setSeasonType("SPRING");
        request.setPlanYear(2026);
        request.setFarmingStartDate(LocalDate.now().plusDays(50)); // < 90 days

        PlanItemRequest item = new PlanItemRequest();
        item.setProductId(testProduct.getId());
        item.setPlannedQuantity(new BigDecimal("300"));
        item.setEstimatedUnitPrice(new BigDecimal("170.00"));
        request.setItems(List.of(item));

        // Should still create but with warning
        PurchasePlanResponse response = purchasePlanService.create(request);
        assertNotNull(response);
    }

    @Test
    @DisplayName("采购订单 - 无供应商资质时失败")
    void testCreatePurchaseOrderNoQualification() {
        // No qualification added for test supplier
        // Should fail or require approval

        PurchaseOrderRequest request = new PurchaseOrderRequest();
        request.setSupplierId(testSupplier.getId());
        request.setWarehouseId(testWarehouse.getId());

        OrderItemRequest item = new OrderItemRequest();
        item.setProductId(testProduct.getId());
        item.setQuantity(new BigDecimal("100"));
        item.setUnitPrice(new BigDecimal("170.00"));
        request.setItems(List.of(item));

        // This should throw due to no qualification
        assertThrows(Exception.class, () -> purchaseOrderService.create(request));
    }

    @Test
    @DisplayName("采购订单 - 供应商资质过期锁定下单")
    void testSupplierQualificationExpired() {
        // Create expired qualification
        SupplierQualificationEntity qual = new SupplierQualificationEntity();
        qual.setSupplierId(testSupplier.getId());
        qual.setQualType("生产许可证");
        qual.setQualNumber("QL-EXP-001");
        qual.setIssueDate(LocalDate.now().minusYears(2));
        qual.setExpiryDate(LocalDate.now().minusDays(1)); // Expired yesterday
        qual.setStatus("EXPIRED");
        qualificationRepository.save(qual);

        PurchaseOrderRequest request = new PurchaseOrderRequest();
        request.setSupplierId(testSupplier.getId());

        OrderItemRequest item = new OrderItemRequest();
        item.setProductId(testProduct.getId());
        item.setQuantity(new BigDecimal("50"));
        item.setUnitPrice(new BigDecimal("170.00"));
        request.setItems(List.of(item));

        // Should throw - qualification expired
        assertThrows(Exception.class, () -> purchaseOrderService.create(request));
    }
}
