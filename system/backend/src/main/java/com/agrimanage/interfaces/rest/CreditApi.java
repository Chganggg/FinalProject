package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.BossUnlockRequest;
import com.agrimanage.interfaces.dto.CreditApplicationRequest;
import com.agrimanage.interfaces.dto.CreditApplicationResponse;
import com.agrimanage.interfaces.dto.CreditCheckResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.Map;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RequestMapping("/api/sales")
public interface CreditApi {

    @PostMapping("/credit-applications")
    ApiResult<CreditApplicationResponse> createApplication(@Valid @RequestBody CreditApplicationRequest request);

    @GetMapping("/credit-applications")
    ApiResult<PageResponse<CreditApplicationResponse>> listApplications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status);

    @GetMapping("/credit-applications/{id}")
    ApiResult<CreditApplicationResponse> getApplication(@PathVariable @NotNull Long id);

    @PostMapping("/credit-applications/{id}/approve")
    ApiResult<CreditApplicationResponse> approveApplication(@PathVariable @NotNull Long id,
                                                            @RequestBody(required = false) Map<String, Object> request);

    @PostMapping("/credit-applications/{id}/reject")
    ApiResult<CreditApplicationResponse> rejectApplication(@PathVariable @NotNull Long id,
                                                           @RequestBody(required = false) Map<String, Object> request);

    @PostMapping("/credit/check")
    ApiResult<CreditCheckResponse> checkCredit(@Valid @RequestBody Map<String, Object> request);

    @PostMapping("/credit/boss-unlock")
    ApiResult<Void> bossUnlock(@Valid @RequestBody BossUnlockRequest request);
}
