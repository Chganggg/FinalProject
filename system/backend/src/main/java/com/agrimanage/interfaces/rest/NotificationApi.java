package com.agrimanage.interfaces.rest;

import com.agrimanage.interfaces.dto.ApiResult;
import com.agrimanage.interfaces.dto.NotificationResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.UnreadCountResponse;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@RequestMapping("/api/notifications")
public interface NotificationApi {

    @GetMapping
    ApiResult<PageResponse<NotificationResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size);

    @PostMapping("/read")
    ApiResult<Void> markAsRead(@Valid @RequestBody Map<String, Object> request);

    @PostMapping("/read-all")
    ApiResult<Void> markAllAsRead();

    @GetMapping("/unread-count")
    ApiResult<UnreadCountResponse> unreadCount();

    @PostMapping("/mock-sms")
    ApiResult<Void> mockSms(@Valid @RequestBody(required = false) Map<String, Object> request);

    @PostMapping("/mock-app-push")
    ApiResult<Void> mockAppPush(@Valid @RequestBody(required = false) Map<String, Object> request);
}
