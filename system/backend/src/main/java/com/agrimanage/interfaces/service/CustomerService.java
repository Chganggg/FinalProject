package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.CreateCustomerRequest;
import com.agrimanage.interfaces.dto.CreditProfileRequest;
import com.agrimanage.interfaces.dto.CreditProfileResponse;
import com.agrimanage.interfaces.dto.CustomerPriceResponse;
import com.agrimanage.interfaces.dto.CustomerResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PurchaseHistoryResponse;
import com.agrimanage.interfaces.dto.UpdateCustomerRequest;
import java.util.List;

public interface CustomerService {

    PageResponse<CustomerResponse> list(int page, int size);

    CustomerResponse create(CreateCustomerRequest req);

    CustomerResponse update(Long id, UpdateCustomerRequest req);

    CustomerResponse getById(Long id);

    CreditProfileResponse getCredit(Long id);

    List<PurchaseHistoryResponse> getPurchaseHistory(Long id);

    List<CustomerPriceResponse> getPriceHistory(Long id);

    void setCreditProfile(Long id, CreditProfileRequest req);
}
