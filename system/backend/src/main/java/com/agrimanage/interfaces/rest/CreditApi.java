package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.CreditApplicationResponse;
import com.agrimanage.interfaces.dto.CreditCheckResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RequestMapping("/api/sales")
public interface CreditApi {

    @PostMapping("/credit-applications")
    ApiResult<CreditApplicationResponse> createApplication(@Valid @RequestBody Object request);

    @GetMapping("/credit-applications")
    ApiResult<PageResponse<CreditApplicationResponse>> listApplications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @PostMapping("/credit/check")
    ApiResult<CreditCheckResponse> checkCredit(@Valid @RequestBody Object request);

    @PostMapping("/credit/boss-unlock")
    ApiResult<Void> bossUnlock(@Valid @RequestBody Object request);
}
