package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.BossUnlockRequest;
import com.agrimanage.interfaces.dto.CreditApplicationRequest;
import com.agrimanage.interfaces.dto.CreditApplicationResponse;
import com.agrimanage.interfaces.dto.CreditCheckResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.rest.CreditApi;
import com.agrimanage.interfaces.service.CreditService;
import java.math.BigDecimal;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class CreditController implements CreditApi {
    private final CreditService creditService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<CreditApplicationResponse> createApplication(CreditApplicationRequest request) {
        return ApiResult.ok(creditService.apply(request));
    }

    @Override
    public ApiResult<PageResponse<CreditApplicationResponse>> listApplications(int page, int size, String status) {
        return ApiResult.ok(creditService.list(page, size, status));
    }

    @Override
    public ApiResult<CreditApplicationResponse> getApplication(Long id) {
        return ApiResult.ok(creditService.getById(id));
    }

    @Override
    public ApiResult<CreditApplicationResponse> approveApplication(Long id, Map<String, Object> request) {
        return ApiResult.ok(creditService.approve(id, commentOf(request)));
    }

    @Override
    public ApiResult<CreditApplicationResponse> rejectApplication(Long id, Map<String, Object> request) {
        return ApiResult.ok(creditService.reject(id, commentOf(request)));
    }

    @Override
    public ApiResult<CreditCheckResponse> checkCredit(Map<String, Object> request) {
        return ApiResult.ok(creditService.check(toLong(request.get("customerId")), toBigDecimal(request.get("amount"))));
    }

    @Override
    public ApiResult<Void> bossUnlock(BossUnlockRequest request) {
        creditService.bossUnlock(request);
        return ApiResult.ok(null);
    }

    private String commentOf(Map<String, Object> request) {
        return request == null ? "" : String.valueOf(request.getOrDefault("comment", ""));
    }

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof Number ? ((Number) value).longValue() : Long.valueOf(String.valueOf(value));
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        return value instanceof BigDecimal ? (BigDecimal) value : new BigDecimal(String.valueOf(value));
    }
}
