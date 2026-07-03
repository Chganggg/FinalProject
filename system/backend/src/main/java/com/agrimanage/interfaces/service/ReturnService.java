package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PerformanceResponse;
import com.agrimanage.interfaces.dto.ReturnRequest;
import com.agrimanage.interfaces.dto.ReturnResponse;
import com.agrimanage.interfaces.dto.WarehouseCheckRequest;
import java.util.List;

public interface ReturnService {

    ReturnResponse createReturn(ReturnRequest req);

    PageResponse<ReturnResponse> list(int page, int size);

    void warehouseCheck(Long id, WarehouseCheckRequest req);

    void financeSettle(Long id);

    void recalculatePerformance();

    List<PerformanceResponse> getPerformance();
}
