package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.persistence.entity.AuditLogEntity;
import com.agrimanage.infrastructure.persistence.repository.AuditLogRepository;
import com.agrimanage.interfaces.dto.AuditLogResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.service.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditQueryServiceImpl implements AuditService {

    private final AuditLogRepository auditLogRepository;

    @Override
    public PageResponse<AuditLogResponse> list(int page, int size, String username,
                                                LocalDateTime start, LocalDateTime end) {
        List<AuditLogEntity> all = auditLogRepository.findAll();
        List<AuditLogResponse> content = all.stream()
                .skip((long) page * size)
                .limit(size)
                .map(this::toResponse)
                .collect(Collectors.toList());
        PageResponse<AuditLogResponse> resp = new PageResponse<>();
        resp.setContent(content);
        resp.setPage(page);
        resp.setSize(size);
        resp.setTotalElements((long) all.size());
        resp.setTotalPages((int) Math.ceil((double) all.size() / size));
        return resp;
    }

    @Override
    public AuditLogResponse getById(Long id) {
        AuditLogEntity log = auditLogRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("审计日志不存在"));
        return toResponse(log);
    }

    @Override
    public void exportAsync() {
        log.info("导出审计日志（异步）");
    }

    @Override
    public List<AuditLogResponse> getByBusiness(String businessType, String businessId) {
        return auditLogRepository.findByBusinessTypeAndBusinessId(businessType, businessId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    private AuditLogResponse toResponse(AuditLogEntity l) {
        AuditLogResponse r = new AuditLogResponse();
        r.setId(l.getId());
        r.setUsername(l.getUsername());
        r.setAction(l.getAction());
        r.setBusinessType(l.getBusinessType());
        r.setBusinessId(l.getBusinessId());
        r.setDetail(l.getDetail());
        r.setIpAddress(l.getIpAddress());
        r.setCreatedAt(l.getCreatedAt());
        return r;
    }
}
