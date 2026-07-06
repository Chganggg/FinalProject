package com.agrimanage.application;

import com.agrimanage.infrastructure.persistence.entity.RoleEntity;
import com.agrimanage.infrastructure.persistence.entity.UserRoleEntity;
import com.agrimanage.infrastructure.security.CustomUserDetailsService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class RoleAccessServiceTest extends BaseServiceTest {

    @Autowired
    private CustomUserDetailsService customUserDetailsService;

    @Autowired
    private com.agrimanage.infrastructure.persistence.repository.UserRoleRepository userRoleRepository;

    @Test
    @DisplayName("Spring Security authorities use role names so role-based access can work")
    void userDetailsAuthoritiesUseRoleNamesNotNumericRoleIds() {
        RoleEntity warehouseRole = roleRepository.findByName("ROLE_WAREHOUSE")
                .orElseGet(() -> {
                    RoleEntity role = new RoleEntity();
                    role.setName("ROLE_WAREHOUSE");
                    role.setDescription("Warehouse manager");
                    role.setCreatedAt(LocalDateTime.now());
                    return roleRepository.save(role);
                });

        UserRoleEntity userRole = new UserRoleEntity();
        userRole.setUserId(testUser.getId());
        userRole.setRoleId(warehouseRole.getId());
        userRoleRepository.save(userRole);

        UserDetails details = customUserDetailsService.loadUserByUsername(testUser.getUsername());

        assertThat(details.getAuthorities())
                .extracting(Object::toString)
                .contains("ROLE_WAREHOUSE")
                .doesNotContain("ROLE_" + warehouseRole.getId());
    }
}
