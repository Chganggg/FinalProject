package com.agrimanage.application.service.impl;

import com.agrimanage.infrastructure.audit.AuditService;
import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.entity.NotificationEntity;
import com.agrimanage.infrastructure.persistence.repository.NotificationRepository;
import com.agrimanage.infrastructure.persistence.repository.UserRepository;
import com.agrimanage.interfaces.dto.NotificationResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.UnreadCountResponse;
import com.agrimanage.interfaces.service.NotificationService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    @Override
    public PageResponse<NotificationResponse> list(int page, int size) {
        List<NotificationEntity> all = notificationRepository.findByUserId(getCurrentUserId());
        List<NotificationResponse> content = all.stream()
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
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
        Long currentUserId = getCurrentUserId();
        for (Long id : ids) {
            NotificationEntity notification = notificationRepository.findById(id)
                    .orElseThrow(() -> BusinessException.notFound("通知", id));
            if (!currentUserId.equals(notification.getUserId())) {
                throw BusinessException.forbidden("无权操作其他用户的通知");
            }
            notification.setIsRead(true);
            notificationRepository.save(notification);
        }
        auditService.log(getCurrentUsername(), "MARK_READ", "NOTIFICATION",
                ids.toString(), "标记已读: " + ids.size() + " 条", null);
    }

    @Override
    @Transactional
    public void markAllRead() {
        List<NotificationEntity> all = notificationRepository.findByUserIdAndIsReadFalse(getCurrentUserId());
        for (NotificationEntity notification : all) {
            notification.setIsRead(true);
            notificationRepository.save(notification);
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
        NotificationEntity notification = currentUserNotification(notificationId);
        auditService.log(getCurrentUsername(), "MOCK_SMS", "NOTIFICATION",
                String.valueOf(notificationId),
                "[模拟短信发送] 标题: " + notification.getTitle() + ", 内容: " + notification.getContent(), null);
        notification.setType("SMS");
        notification.setIsRead(true);
        notificationRepository.save(notification);
    }

    @Override
    @Transactional
    public void mockAppPush(Long notificationId) {
        NotificationEntity notification = currentUserNotification(notificationId);
        auditService.log(getCurrentUsername(), "MOCK_APP_PUSH", "NOTIFICATION",
                String.valueOf(notificationId),
                "[模拟APP推送] 标题: " + notification.getTitle() + ", 内容: " + notification.getContent(), null);
        notification.setType("APP_PUSH");
        notification.setIsRead(true);
        notificationRepository.save(notification);
    }

    @Override
    @Transactional
    public void createNotification(Long userId, String title, String content, String type,
                                   String businessType, String businessId) {
        NotificationEntity notification = new NotificationEntity();
        notification.setUserId(userId);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setType(type != null ? type : "SYSTEM");
        notification.setIsRead(false);
        notification.setBusinessType(businessType);
        notification.setBusinessId(businessId);
        notification.setCreatedAt(LocalDateTime.now());
        notificationRepository.save(notification);

        auditService.logCreate(getCurrentUsername(), "NOTIFICATION",
                String.valueOf(notification.getId()), "创建通知: " + title);
    }

    private NotificationEntity currentUserNotification(Long notificationId) {
        NotificationEntity notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> BusinessException.notFound("通知", notificationId));
        if (!getCurrentUserId().equals(notification.getUserId())) {
            throw BusinessException.forbidden("无权操作其他用户的通知");
        }
        return notification;
    }

    private Long getCurrentUserId() {
        String username = getCurrentUsername();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> BusinessException.notFound("用户", username))
                .getId();
    }

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private NotificationResponse toResponse(NotificationEntity notification) {
        NotificationResponse resp = new NotificationResponse();
        resp.setId(notification.getId());
        resp.setTitle(notification.getTitle());
        resp.setContent(notification.getContent());
        resp.setType(notification.getType());
        resp.setIsRead(notification.getIsRead());
        resp.setBusinessType(notification.getBusinessType());
        resp.setBusinessId(notification.getBusinessId());
        resp.setCreatedAt(notification.getCreatedAt());
        return resp;
    }
}
