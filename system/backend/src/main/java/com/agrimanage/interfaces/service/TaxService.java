package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.TaxRuleResponse;
import com.agrimanage.interfaces.dto.TaxValidationRequest;
import com.agrimanage.interfaces.dto.TaxValidationResponse;

public interface TaxService {

    TaxValidationResponse validate(TaxValidationRequest req);

    TaxRuleResponse getByProduct(Long productId);
}
