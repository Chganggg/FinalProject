package com.agrimanage.application;

import com.agrimanage.interfaces.service.ApprovalService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;

class ApprovalCenterSeedDataTest extends BaseServiceTest {

    @Autowired
    private ApprovalService approvalService;

    @Test
    void bossCanSeePendingAndProcessedDemoApprovals() {
        loginAs("boss");

        var pending = approvalService.listPending(0, 20).getContent();
        var processed = approvalService.list(0, 20, "APPROVED,REJECTED").getContent();

        assertThat(pending)
                .extracting("title")
                .contains("大额赊销申请：郑州绿丰合作社", "大额采购审批：春耕尿素备货");
        assertThat(processed)
                .extracting("title")
                .contains("赊销审批已通过：豫北种植大户王建国", "成本调整驳回：供应商临时加价");
    }

    private void loginAs(String username) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, "N/A",
                        List.of(new SimpleGrantedAuthority("ROLE_BOSS"))));
    }
}
