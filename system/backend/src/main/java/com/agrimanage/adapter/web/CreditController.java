package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.BossUnlockRequest;
import com.agrimanage.interfaces.dto.CreditApplicationRequest;
import com.agrimanage.interfaces.dto.CreditApplicationResponse;
import com.agrimanage.interfaces.dto.CreditCheckResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.rest.CreditApi;
import com.agrimanage.interfaces.service.CreditService;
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
    public ApiResult<CreditApplicationResponse> createApplication(Object request) {
        return ApiResult.ok(creditService.apply((CreditApplicationRequest) request));
    }

    @Override
    public ApiResult<PageResponse<CreditApplicationResponse>> listApplications(int page, int size) {
        return ApiResult.ok(creditService.list(page, size));
    }

    @Override
    public ApiResult<CreditCheckResponse> checkCredit(Object request) {
        return ApiResult.ok(creditService.check(null, null));
    }

    @Override
    public ApiResult<Void> bossUnlock(Object request) {
        creditService.bossUnlock((BossUnlockRequest) request);
        return ApiResult.ok(null);
    }
}
