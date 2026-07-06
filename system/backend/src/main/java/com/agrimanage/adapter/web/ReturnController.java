package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.PerformanceResponse;
import com.agrimanage.interfaces.dto.ReturnRequest;
import com.agrimanage.interfaces.dto.ReturnResponse;
import com.agrimanage.interfaces.dto.WarehouseCheckRequest;
import com.agrimanage.interfaces.rest.ReturnApi;
import com.agrimanage.interfaces.service.ReturnService;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ReturnController implements ReturnApi {
    private final ReturnService returnService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<ReturnResponse> createReturn(ReturnRequest request) {
        return ApiResult.ok(returnService.createReturn(request));
    }

    @Override
    public ApiResult<PageResponse<ReturnResponse>> listReturns(int page, int size) {
        return ApiResult.ok(returnService.list(page, size));
    }

    @Override
    public ApiResult<Void> warehouseCheck(Long id, WarehouseCheckRequest request) {
        returnService.warehouseCheck(id, request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> financeSettle(Long id, Map<String, Object> request) {
        returnService.financeSettle(id);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> recalculatePerformance() {
        returnService.recalculatePerformance();
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<List<PerformanceResponse>> listPerformance() {
        return ApiResult.ok(returnService.getPerformance());
    }
}
