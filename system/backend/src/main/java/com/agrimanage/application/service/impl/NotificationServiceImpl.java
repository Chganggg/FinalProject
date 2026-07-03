package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.audit.AuditService;
import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.NotificationEntity;
import com.agrimanage.infrastructure.persistence.repository.NotificationRepository;
import com.agrimanage.interfaces.dto.NotificationResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.UnreadCountResponse;
import com.agrimanage.interfaces.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final AuditService auditService;

    @Override
    public PageResponse<NotificationResponse> list(int page, int size) {
        String username = getCurrentUsername();
        List<NotificationEntity> all = notificationRepository.findByUserId(getCurrentUserId());
        List<NotificationResponse> content = all.stream()
                .skip((long) page * size)
                .limit(size)
                .map(this::toResponse)
                .collect(Collectors.toList());
        PageResponse<NotificationResponse> resp = new PageResponse<>();
        resp.setContent(content);
        resp.setPage(page);
        resp.setSize(size);
        resp.setTotalElements(all.size());
        resp.setTotalPages((int) Math.ceil((double) all.size() / size));
        return resp;
    }

    @Override
    @Transactional
    public void markRead(List<Long> ids) {
        for (Long id : ids) {
            NotificationEntity n = notificationRepository.findById(id)
                    .orElseThrow(() -> BusinessException.notFound("通知", id));
            n.setIsRead(true);
            notificationRepository.save(n);
        }
        auditService.log(getCurrentUsername(), "MARK_READ", "NOTIFICATION",
                ids.toString(), "标记已读: " + ids.size() + " 条", null);
    }

    @Override
    @Transactional
    public void markAllRead() {
        List<NotificationEntity> all = notificationRepository.findByUserIdAndIsReadFalse(
                getCurrentUserId());
        for (NotificationEntity n : all) {
            n.setIsRead(true);
            notificationRepository.save(n);
        }
        auditService.log(getCurrentUsername(), "MARK_ALL_READ", "NOTIFICATION",
                null, "全部标记已读: " + all.size() + " 条", null);
    }

    @Override
    public UnreadCountResponse getUnreadCount() {
        long count = notificationRepository.countByUserIdAndIsReadFalse(getCurrentUserId());
        UnreadCountResponse resp = new UnreadCountResponse();
        resp.setUnreadCount((int) count);
        return resp;
    }

    @Override
    @Transactional
    public void mockSms(Long notificationId) {
        NotificationEntity n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> BusinessException.notFound("通知", notificationId));

        auditService.log(getCurrentUsername(), "MOCK_SMS", "NOTIFICATION",
                String.valueOf(notificationId),
                "[模拟短信发送] 标题: " + n.getTitle() + ", 内容: " + n.getContent(), null);

        n.setType("SMS");
        n.setIsRead(true);
        notificationRepository.save(n);
    }

    @Override
    @Transactional
    public void mockAppPush(Long notificationId) {
        NotificationEntity n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> BusinessException.notFound("通知", notificationId));

        auditService.log(getCurrentUsername(), "MOCK_APP_PUSH", "NOTIFICATION",
                String.valueOf(notificationId),
                "[模拟APP推送] 标题: " + n.getTitle() + ", 内容: " + n.getContent(), null);

        n.setType("APP_PUSH");
        n.setIsRead(true);
        notificationRepository.save(n);
    }

    @Override
    @Transactional
    public void createNotification(Long userId, String title, String content, String type,
                                   String businessType, String businessId) {
        NotificationEntity n = new NotificationEntity();
        n.setUserId(userId);
        n.setTitle(title);
        n.setContent(content);
        n.setType(type != null ? type : "SYSTEM");
        n.setIsRead(false);
        n.setBusinessType(businessType);
        n.setBusinessId(businessId);
        n.setCreatedAt(LocalDateTime.now());
        notificationRepository.save(n);

        auditService.logCreate(getCurrentUsername(), "NOTIFICATION",
                String.valueOf(n.getId()), "创建通知: " + title);
    }

    private Long getCurrentUserId() {
        String username = getCurrentUsername();
        return 1L;
    }

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private NotificationResponse toResponse(NotificationEntity n) {
        NotificationResponse resp = new NotificationResponse();
        resp.setId(n.getId());
        resp.setTitle(n.getTitle());
        resp.setContent(n.getContent());
        resp.setType(n.getType());
        resp.setIsRead(n.getIsRead());
        resp.setBusinessType(n.getBusinessType());
        resp.setBusinessId(String.valueOf(n.getBusinessId()) != null ? String.valueOf(n.getBusinessId()) : null);
        resp.setCreatedAt(n.getCreatedAt());
        return resp;
    }
}
