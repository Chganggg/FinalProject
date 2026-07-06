package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.FreezeCreditRequest;
import com.agrimanage.interfaces.dto.ReceivableAgingResponse;
import com.agrimanage.interfaces.dto.ReceivableResponse;
import com.agrimanage.interfaces.rest.ReceivableApi;
import com.agrimanage.interfaces.service.ReceivableService;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ReceivableController implements ReceivableApi {
    private final ReceivableService receivableService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<List<ReceivableAgingResponse>> agingReport() {
        return ApiResult.ok(receivableService.getAging());
    }

    @Override
    public ApiResult<List<ReceivableResponse>> listByCustomer(Long customerId) {
        return ApiResult.ok(receivableService.getByCustomer(customerId));
    }

    @Override
    public ApiResult<Void> freezeCredit(FreezeCreditRequest request) {
        receivableService.freezeCredit(request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> collectionTask(Map<String, Object> request) {
        receivableService.generateCollectionTask();
        return ApiResult.ok(null);
    }
}
