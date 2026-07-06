package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.ApprovalActionRequest;
import com.agrimanage.interfaces.dto.CheckResultRequest;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.StockCheckRequest;
import com.agrimanage.interfaces.dto.StockCheckResponse;
import com.agrimanage.interfaces.rest.StockCheckApi;
import com.agrimanage.interfaces.service.StockCheckService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class StockCheckController implements StockCheckApi {
    private final StockCheckService stockCheckService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<StockCheckResponse> create(StockCheckRequest request) {
        return ApiResult.ok(stockCheckService.createTask(request));
    }

    @Override
    public ApiResult<PageResponse<StockCheckResponse>> list(int page, int size) {
        return ApiResult.ok(stockCheckService.list(page, size));
    }

    @Override
    public ApiResult<StockCheckResponse> getById(Long id) {
        return ApiResult.ok(stockCheckService.getById(id));
    }

    @Override
    public ApiResult<Void> submitResults(Long id, List<CheckResultRequest> request) {
        stockCheckService.addResults(id, request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> complete(Long id) {
        stockCheckService.complete(id);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> diffApproval(Long id, ApprovalActionRequest request) {
        stockCheckService.diffApproval(id, request);
        return ApiResult.ok(null);
    }
}
