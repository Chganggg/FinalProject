package com.agrimanage.application;

import com.agrimanage.infrastructure.persistence.entity.AccountsReceivableEntity;
import com.agrimanage.interfaces.dto.CreditUnlockRequest;
import com.agrimanage.interfaces.dto.ReceivableResponse;
import com.agrimanage.interfaces.service.DecisionControlService;
import com.agrimanage.interfaces.service.ReceivableService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;

class BossCreditUnlockSyncTest extends BaseServiceTest {

    @Autowired
    private DecisionControlService decisionControlService;

    @Autowired
    private ReceivableService receivableService;

    @Test
    void bossCreditUnlockClearsFinanceReceivableFreezeFlags() {
        testCreditProfile.setStatus("LOCKED");
        creditProfileRepository.save(testCreditProfile);

        AccountsReceivableEntity receivable = new AccountsReceivableEntity();
        receivable.setCustomerId(testCustomer.getId());
        receivable.setOrderId(1L);
        receivable.setTotalAmount(new BigDecimal("1000.00"));
        receivable.setPaidAmount(BigDecimal.ZERO);
        receivable.setBalance(new BigDecimal("1000.00"));
        receivable.setDueDate(LocalDate.now().minusDays(3));
        receivable.setStatus("OVERDUE");
        receivable.setFreezeCredit(true);
        receivable.setCreatedAt(LocalDateTime.now());
        accountsReceivableRepository.save(receivable);

        loginAsBoss();

        decisionControlService.creditUnlock(new CreditUnlockRequest(
                testCustomer.getId(), "老板二次授权", "BOSS_ADMIN_9527"));

        assertThat(creditProfileRepository.findByCustomerId(testCustomer.getId()).orElseThrow().getStatus())
                .isEqualTo("NORMAL");
        assertThat(receivableService.getByCustomer(testCustomer.getId()))
                .extracting(ReceivableResponse::getFreezeCredit)
                .contains(false)
                .doesNotContain(true);
    }

    private void loginAsBoss() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("boss", "N/A",
                        List.of(new SimpleGrantedAuthority("ROLE_BOSS"))));
    }
}
