package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.rest.ApiFallbackApi;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ApiFallbackController implements ApiFallbackApi {

    @Override
    public ResponseEntity<ApiResult<Void>> unmatchedApi(HttpServletRequest request) {
        String path = request.getRequestURI();
        String method = request.getMethod();
        String message = "接口未实现或前端路径未对齐: " + method + " " + path;
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResult.notFound(message));
    }
}
