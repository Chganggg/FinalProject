package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.BossUnlockRequest;
import com.agrimanage.interfaces.dto.CreditApplicationRequest;
import com.agrimanage.interfaces.dto.CreditApplicationResponse;
import com.agrimanage.interfaces.dto.CreditCheckResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import java.math.BigDecimal;

public interface CreditService {

    CreditApplicationResponse apply(CreditApplicationRequest req);

    PageResponse<CreditApplicationResponse> list(int page, int size, String status);

    CreditApplicationResponse getById(Long id);

    CreditApplicationResponse approve(Long id, String comment);

    CreditApplicationResponse reject(Long id, String comment);

    CreditCheckResponse check(Long customerId, BigDecimal amount);

    void bossUnlock(BossUnlockRequest req);
}
