package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.CreateProductRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PriceHistoryResponse;
import com.agrimanage.interfaces.dto.ProductResponse;
import com.agrimanage.interfaces.dto.SafetyStockRequest;
import com.agrimanage.interfaces.dto.TaxRuleRequest;
import com.agrimanage.interfaces.dto.ToxicityRuleRequest;
import com.agrimanage.interfaces.dto.UpdateProductRequest;
import java.util.List;

public interface ProductService {

    PageResponse<ProductResponse> list(int page, int size, String category);

    ProductResponse create(CreateProductRequest req);

    ProductResponse update(Long id, UpdateProductRequest req);

    ProductResponse getById(Long id);

    void setTaxRule(Long productId, TaxRuleRequest req);

    void setSafetyStock(Long productId, SafetyStockRequest req);

    void setToxicityRule(Long productId, ToxicityRuleRequest req);

    List<PriceHistoryResponse> getPriceHistory(Long productId);
}
