package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PaymentRequest;
import com.agrimanage.interfaces.dto.PaymentResponse;

public interface PaymentService {

    PaymentResponse create(PaymentRequest req);

    PageResponse<PaymentResponse> list(int page, int size);

    void confirm(Long id);
}
