package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.CreateSalesOrderRequest;
import com.agrimanage.interfaces.dto.CreditProfileResponse;
import com.agrimanage.interfaces.dto.CustomerPriceResponse;
import com.agrimanage.interfaces.dto.CustomerProfileResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PurchaseHistoryResponse;
import com.agrimanage.interfaces.dto.SalesOrderResponse;
import java.util.List;

public interface SalesService {

    PageResponse<CustomerProfileResponse> searchCustomers(int page, int size, String keyword);

    CustomerProfileResponse getCustomerProfile(Long id);

    CreditProfileResponse getCustomerCredit(Long id);

    List<PurchaseHistoryResponse> getLastPurchases(Long id);

    List<CustomerPriceResponse> getLastPrices(Long id);

    SalesOrderResponse createOrder(CreateSalesOrderRequest req);

    PageResponse<SalesOrderResponse> listOrders(int page, int size);

    SalesOrderResponse getOrder(Long id);

    void confirmOrder(Long id);

    void cancelOrder(Long id);

    void lockInventory(Long id);
}
