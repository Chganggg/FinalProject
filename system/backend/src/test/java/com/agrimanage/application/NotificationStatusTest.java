package com.agrimanage.application;

import com.agrimanage.infrastructure.persistence.entity.NotificationEntity;
import com.agrimanage.infrastructure.persistence.entity.UserEntity;
import com.agrimanage.infrastructure.persistence.repository.NotificationRepository;
import com.agrimanage.interfaces.service.NotificationService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NotificationStatusTest extends BaseServiceTest {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private NotificationRepository notificationRepository;

    @Test
    void notificationListAndUnreadCountUseCurrentLoggedInUserAndUpdateAfterRead() {
        UserEntity otherUser = createUser("other-notify-user");
        NotificationEntity mine = createNotification(testUser.getId(), "我的通知");
        createNotification(otherUser.getId(), "别人的通知");

        loginAs(testUser.getUsername());

        assertThat(notificationService.list(0, 20).getContent())
                .extracting("title")
                .containsExactly("我的通知");
        assertThat(notificationService.getUnreadCount().getUnreadCount()).isEqualTo(1);

        notificationService.markRead(List.of(mine.getId()));

        assertThat(notificationService.getUnreadCount().getUnreadCount()).isZero();
        assertThat(notificationRepository.findById(mine.getId()).orElseThrow().getIsRead()).isTrue();
        assertThat(notificationRepository.findById(mine.getId())).isPresent();
        loginAs(otherUser.getUsername());
        assertThat(notificationService.getUnreadCount().getUnreadCount()).isEqualTo(1);
        assertThatThrownBy(() -> notificationService.markRead(List.of(mine.getId())))
                .hasMessageContaining("无权操作其他用户的通知");
        assertThat(notificationRepository.findById(mine.getId()).orElseThrow().getIsRead()).isTrue();
    }

    private NotificationEntity createNotification(Long userId, String title) {
        NotificationEntity notification = new NotificationEntity();
        notification.setUserId(userId);
        notification.setTitle(title);
        notification.setContent(title);
        notification.setType("SYSTEM");
        notification.setIsRead(false);
        notification.setCreatedAt(LocalDateTime.now());
        return notificationRepository.save(notification);
    }

    private UserEntity createUser(String username) {
        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode("123456"));
        user.setRealName(username);
        user.setEnabled(true);
        user.setCreatedAt(LocalDateTime.now());
        return userRepository.save(user);
    }

    private void loginAs(String username) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, "N/A",
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
    }
}
