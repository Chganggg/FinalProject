package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.FreezeCreditRequest;
import com.agrimanage.interfaces.dto.ReceivableAgingResponse;
import com.agrimanage.interfaces.dto.ReceivableResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/finance")
public interface ReceivableApi {

    @GetMapping("/ar/aging")
    ApiResult<List<ReceivableAgingResponse>> agingReport();

    @GetMapping("/ar/customer/{customerId}")
    ApiResult<List<ReceivableResponse>> listByCustomer(@PathVariable @NotNull Long customerId);

    @PostMapping("/receivables/freeze-credit")
    ApiResult<Void> freezeCredit(@Valid @RequestBody FreezeCreditRequest request);

    @PostMapping("/receivables/collection-task")
    ApiResult<Void> collectionTask(@RequestBody(required = false) Map<String, Object> request);
}
