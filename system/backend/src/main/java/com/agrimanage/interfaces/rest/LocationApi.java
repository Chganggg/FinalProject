package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.LocationResponse;
import com.agrimanage.interfaces.dto.ToxicityValidationResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/locations")
public interface LocationApi {

    @GetMapping("/available/{productId}")
    ApiResult<List<LocationResponse>> listAvailable(@PathVariable @NotNull Long productId);

    @PostMapping("/validate-toxicity")
    ApiResult<ToxicityValidationResponse> validateToxicity(@Valid @RequestBody Map<String, Object> request);
}
