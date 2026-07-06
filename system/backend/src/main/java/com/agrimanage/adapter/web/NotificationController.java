package com.agrimanage.adapter.web;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.NotificationResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.UnreadCountResponse;
import com.agrimanage.interfaces.rest.NotificationApi;
import com.agrimanage.interfaces.service.NotificationService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
    public ApiResult<Void> markAsRead(Map<String, Object> request) {
        notificationService.markRead(parseIds(request));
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
    public ApiResult<Void> mockSms(Map<String, Object> request) {
        notificationService.mockSms(parseId(request));
        return ApiResult.ok(null);
    }

    @Override
    public ApiResult<Void> mockAppPush(Map<String, Object> request) {
        notificationService.mockAppPush(parseId(request));
        return ApiResult.ok(null);
    }

    private List<Long> parseIds(Map<String, Object> request) {
        List<Long> ids = new ArrayList<>();
        if (request == null) {
            return ids;
        }
        Object value = request.getOrDefault("ids", request.get("id"));
        if (value instanceof Iterable<?> iterable) {
            for (Object item : iterable) {
                Long id = toLong(item);
                if (id != null) {
                    ids.add(id);
                }
            }
        } else {
            Long id = toLong(value);
            if (id != null) {
                ids.add(id);
            }
        }
        return ids;
    }

    private Long parseId(Map<String, Object> request) {
        if (request == null) {
            return null;
        }
        return toLong(request.getOrDefault("notificationId", request.get("id")));
    }

    private Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value == null || value.toString().isBlank()) {
            return null;
        }
        return Long.parseLong(value.toString());
    }
}
