package com.agrimanage.application;

import com.agrimanage.infrastructure.exception.BusinessException;
import com.agrimanage.infrastructure.persistence.repository.UserRepository;
import com.agrimanage.infrastructure.persistence.repository.UserRoleRepository;
import com.agrimanage.interfaces.dto.LoginRequest;
import com.agrimanage.interfaces.dto.LoginResponse;
import com.agrimanage.interfaces.dto.RegisterRequest;
import com.agrimanage.interfaces.service.AuthService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("h2")
class AuthLoginSeedTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Test
    @DisplayName("built-in admin account logs in with unified demo password 123456")
    void adminCanLoginWithUnifiedDemoPassword() {
        LoginRequest request = new LoginRequest();
        request.setUsername("admin");
        request.setPassword("123456");

        LoginResponse response = authService.login(request);

        assertThat(response.getToken()).isNotBlank();
        assertThat(response.getRoles()).contains("ROLE_ADMIN");
    }

    @Test
    @DisplayName("built-in boss account uses boss role")
    void bossCanLoginWithBossRole() {
        LoginRequest request = new LoginRequest();
        request.setUsername("boss");
        request.setPassword("123456");

        LoginResponse response = authService.login(request);

        assertThat(response.getToken()).isNotBlank();
        assertThat(response.getRoles()).contains("ROLE_BOSS");
        assertThat(response.getRoles()).doesNotContain("ROLE_ADMIN");
    }

    @Test
    @DisplayName("registered account waits for boss or admin role assignment before login")
    void registeredAccountHasNoRoleAndCannotLoginBeforeAssignment() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("pending_user");
        request.setPassword("123456");
        request.setRealName("待分配用户");
        request.setDepartment("销售部");

        LoginResponse registered = authService.register(request);

        assertThat(registered.getToken()).isNull();
        assertThat(registered.getRoles()).isEmpty();
        Long userId = userRepository.findByUsername("pending_user").orElseThrow().getId();
        assertThat(userRoleRepository.findByUserId(userId)).isEmpty();

        LoginRequest login = new LoginRequest();
        login.setUsername("pending_user");
        login.setPassword("123456");

        assertThatThrownBy(() -> authService.login(login))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("尚未分配职责");
    }
}
