package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.NotificationResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.UnreadCountResponse;
import com.agrimanage.interfaces.rest.NotificationApi;
import com.agrimanage.interfaces.service.NotificationService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class NotificationController implements NotificationApi {
    private final NotificationService notificationService;

    private String getCurrentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Override
    public ApiResult<PageResponse<NotificationResponse>> list(int page, int size) {
        return ApiResult.ok(notificationService.list(page, size));
    }

    @Override
    public ApiResult<Void> markAsRead(Object request) {
        notificationService.markRead((List<Long>) request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> markAllAsRead() {
        notificationService.markAllRead();
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<UnreadCountResponse> unreadCount() {
        return ApiResult.ok(notificationService.getUnreadCount());
    }

    @Override
    public ApiResult<Void> mockSms(Object request) {
        notificationService.mockSms((Long) request);
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> mockAppPush(Object request) {
        notificationService.mockAppPush((Long) request);
        return ApiResult.ok(null);
    }
}
