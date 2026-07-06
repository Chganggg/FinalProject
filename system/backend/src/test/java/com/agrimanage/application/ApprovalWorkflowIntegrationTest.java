package com.agrimanage.application;

import com.agrimanage.infrastructure.persistence.entity.ApprovalFlowEntity;
import com.agrimanage.infrastructure.persistence.entity.UserEntity;
import com.agrimanage.infrastructure.persistence.repository.ApprovalFlowRepository;
import com.agrimanage.infrastructure.persistence.repository.ApprovalTaskRepository;
import com.agrimanage.infrastructure.persistence.repository.SalesCreditApplicationRepository;
import com.agrimanage.interfaces.dto.ApprovalActionRequest;
import com.agrimanage.interfaces.dto.ApprovalResponse;
import com.agrimanage.interfaces.dto.CreditApplicationRequest;
import com.agrimanage.interfaces.dto.CreditApplicationResponse;
import com.agrimanage.interfaces.service.ApprovalService;
import com.agrimanage.interfaces.service.CreditService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;

class ApprovalWorkflowIntegrationTest extends BaseServiceTest {

    @Autowired
    private CreditService creditService;

    @Autowired
    private ApprovalService approvalService;

    @Autowired
    private ApprovalFlowRepository approvalFlowRepository;

    @Autowired
    private ApprovalTaskRepository approvalTaskRepository;

    @Autowired
    private SalesCreditApplicationRepository creditApplicationRepository;

    @Test
    void creditApplicationRequiringBossApprovalAppearsInBossApprovalCenterAndUpdatesBusinessStatus() {
        UserEntity boss = ensureUser("boss");
        loginAs(testUser.getUsername(), "ROLE_SALESMAN");

        CreditApplicationRequest request = new CreditApplicationRequest();
        request.setCustomerId(testCustomer.getId());
        request.setCreditAmount(new BigDecimal("6000.00"));
        request.setCreditDays(60);

        CreditApplicationResponse application = creditService.apply(request);

        ApprovalFlowEntity flow = approvalFlowRepository
                .findByBusinessTypeAndBusinessId("CREDIT_APPLICATION", String.valueOf(application.getId()))
                .stream()
                .findFirst()
                .orElseThrow();
        assertThat(flow.getStatus()).isEqualTo("PENDING");
        assertThat(approvalTaskRepository.findByApproverAndStatus(boss.getUsername(), "PENDING"))
                .extracting("flowId")
                .contains(flow.getId());

        loginAs(boss.getUsername(), "ROLE_BOSS");
        assertThat(approvalService.listPending(0, 20).getContent())
                .extracting(ApprovalResponse::getId)
                .contains(flow.getId());

        ApprovalActionRequest action = new ApprovalActionRequest();
        action.setComment("同意赊销，老板审批通过");
        approvalService.approve(flow.getId(), action);

        assertThat(approvalFlowRepository.findById(flow.getId()).orElseThrow().getStatus())
                .isEqualTo("APPROVED");
        assertThat(creditApplicationRepository.findById(application.getId()).orElseThrow().getStatus())
                .isEqualTo("APPROVED");
        assertThat(approvalService.listPending(0, 20).getContent())
                .extracting(ApprovalResponse::getId)
                .doesNotContain(flow.getId());
    }

    private UserEntity ensureUser(String username) {
        return userRepository.findByUsername(username).orElseGet(() -> {
            UserEntity user = new UserEntity();
            user.setUsername(username);
            user.setPassword(passwordEncoder.encode("123456"));
            user.setRealName(username);
            user.setDepartment("管理部");
            user.setEnabled(true);
            user.setCreatedAt(LocalDateTime.now());
            return userRepository.save(user);
        });
    }

    private void loginAs(String username, String role) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, "N/A",
                        List.of(new SimpleGrantedAuthority(role))));
    }
}
