package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.CreateSystemRuleRequest;
import com.agrimanage.interfaces.dto.SystemRuleResponse;
import com.agrimanage.interfaces.dto.UpdateSystemRuleRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/system-rules")
public interface SystemRuleApi {

    @GetMapping
    ApiResult<List<SystemRuleResponse>> list();

    @PutMapping("/{id}")
    ApiResult<SystemRuleResponse> update(@PathVariable @NotNull Long id, @Valid @RequestBody UpdateSystemRuleRequest request);

    @PostMapping
    ApiResult<SystemRuleResponse> create(@Valid @RequestBody CreateSystemRuleRequest request);
}
