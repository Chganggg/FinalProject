package com.agrimanage.application;

import com.agrimanage.infrastructure.persistence.entity.CustomerEntity;
import com.agrimanage.interfaces.dto.*;
import com.agrimanage.interfaces.service.SalesService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Transactional
class SalesServiceTest extends BaseServiceTest {

    @Autowired
    private SalesService salesService;

    @Test
    @DisplayName("客户查询应按关键字过滤")
    void testSearchCustomersUsesKeyword() {
        CustomerEntity another = new CustomerEntity();
        another.setName("关键字不匹配客户");
        another.setContactPerson("李四");
        another.setPhone("13999998888");
        another.setCustomerType("INDIVIDUAL");
        another.setCreatedAt(LocalDateTime.now());
        customerRepository.save(another);

        PageResponse<CustomerProfileResponse> result = salesService.searchCustomers(0, 20, testCustomer.getName());

        assertFalse(result.getContent().isEmpty());
        assertTrue(result.getContent().stream().allMatch(c -> c.getName().contains(testCustomer.getName())));
    }

    @Test
    @DisplayName("客户查询 - 返回信用额度信息")
    void testSearchCustomers() {
        PageResponse<CustomerProfileResponse> result = salesService.searchCustomers(0, 10, "测试");
        assertNotNull(result);
        assertTrue(result.getTotalElements() >= 1);
    }

    @Test
    @DisplayName("客户详情 - 包含信用信息")
    void testGetCustomerProfile() {
        CustomerProfileResponse profile = salesService.getCustomerProfile(testCustomer.getId());
        assertNotNull(profile);
        assertEquals(testCustomer.getName(), profile.getName());
    }

    @Test
    @DisplayName("创建销售订单 - 现款订单")
    void testCreateCashOrder() {
        createTestBatch("SALE-CASH-001", new BigDecimal("50"), LocalDate.now().plusYears(1));

        CreateSalesOrderRequest request = new CreateSalesOrderRequest();
        request.setCustomerId(testCustomer.getId());
        request.setPaymentMethod("CASH");
        request.setIsCredit(false);

        SalesOrderItemRequest item = new SalesOrderItemRequest();
        item.setProductId(testProduct.getId());
        item.setQuantity(new BigDecimal("10"));
        request.setItems(List.of(item));

        SalesOrderResponse response = salesService.createOrder(request);
        assertNotNull(response);
        assertNotNull(response.getOrderNo());
        assertTrue(response.getOrderNo().startsWith("SO"));
    }

    @Test
    @DisplayName("创建赊销订单 - 小额自动通过")
    void testCreateCreditOrderSmallAmount() {
        createTestBatch("SALE-CREDIT-001", new BigDecimal("50"), LocalDate.now().plusYears(1));

        CreateSalesOrderRequest request = new CreateSalesOrderRequest();
        request.setCustomerId(testCustomer.getId());
        request.setPaymentMethod("CREDIT");
        request.setIsCredit(true);

        SalesOrderItemRequest item = new SalesOrderItemRequest();
        item.setProductId(testProduct.getId());
        item.setQuantity(new BigDecimal("5")); // ~900 yuan, well under 2000
        request.setItems(List.of(item));

        SalesOrderResponse response = salesService.createOrder(request);
        assertNotNull(response);
        assertEquals("CONFIRMED", response.getStatus()); // Auto-approved for small amounts
    }

    @Test
    @DisplayName("赊销额度80%预警")
    void testCredit80PercentWarning() {
        // Set credit profile to near limit
        testCreditProfile.setUsedCredit(new BigDecimal("80000.00")); // 80% of 100000
        creditProfileRepository.save(testCreditProfile);

        CustomerProfileResponse profile = salesService.getCustomerProfile(testCustomer.getId());
        assertNotNull(profile.getCredit());
        assertNotNull(profile.getCredit().getStatus());
    }

    @Test
    @DisplayName("赊销额度100%锁死")
    void testCredit100PercentLocked() {
        // Set credit fully used
        testCreditProfile.setUsedCredit(new BigDecimal("100000.00"));
        testCreditProfile.setStatus("LOCKED");
        creditProfileRepository.save(testCreditProfile);

        CreateSalesOrderRequest request = new CreateSalesOrderRequest();
        request.setCustomerId(testCustomer.getId());
        request.setPaymentMethod("CREDIT");
        request.setIsCredit(true);

        SalesOrderItemRequest item = new SalesOrderItemRequest();
        item.setProductId(testProduct.getId());
        item.setQuantity(new BigDecimal("10"));
        request.setItems(List.of(item));

        // Should throw or be rejected due to locked credit
        assertThrows(Exception.class, () -> salesService.createOrder(request));
    }
}
