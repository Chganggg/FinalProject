package com.agrimanage.interfaces.service;

import com.agrimanage.interfaces.dto.NotificationResponse;
import com.agrimanage.interfaces.dto.PageResponse;
import com.agrimanage.interfaces.dto.UnreadCountResponse;
import java.util.List;

public interface NotificationService {

    PageResponse<NotificationResponse> list(int page, int size);

    void markRead(List<Long> ids);

    void markAllRead();

    UnreadCountResponse getUnreadCount();

    void mockSms(Long notificationId);

    void mockAppPush(Long notificationId);

    void createNotification(Long userId, String title, String content, String type, String businessType, String businessId);
}
