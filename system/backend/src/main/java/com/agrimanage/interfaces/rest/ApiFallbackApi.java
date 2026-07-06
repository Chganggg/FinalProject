package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;

public interface ApiFallbackApi {

    @RequestMapping("/api/**")
    ResponseEntity<ApiResult<Void>> unmatchedApi(HttpServletRequest request);
}
