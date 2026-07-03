package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.LocationResponse;
import com.agrimanage.interfaces.dto.ToxicityValidationResponse;
import com.agrimanage.interfaces.rest.LocationApi;
import com.agrimanage.interfaces.service.LocationService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class LocationController implements LocationApi {
    private final LocationService locationService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<List<LocationResponse>> listAvailable(Long productId) {
        return ApiResult.ok(locationService.getAvailableForProduct(productId));
    }

    @Override
    public ApiResult<ToxicityValidationResponse> validateToxicity(Object request) {
        return ApiResult.ok(locationService.validateToxicity(null, null));
    }
}
