package com.agrimanage.adapter.web;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class DashboardRoleNavigationTest {

    private String dashboardHtml() throws Exception {
        return Files.readString(
                Path.of("src/main/resources/static/pages/dashboard.html"),
                StandardCharsets.UTF_8
        );
    }

    @Test
    @DisplayName("dashboard declares role page access matrix and filters sidebar before rendering")
    void dashboardFiltersNavigationByRole() throws Exception {
        String html = dashboardHtml();

        assertThat(html).contains("ROLE_PAGE_ACCESS");
        assertThat(html).contains("filterNavConfigByRole");
        assertThat(html).contains("ROLE_ADMIN");
        assertThat(html).contains("ROLE_WAREHOUSE");
        assertThat(html).contains("inventory-inbound");
        assertThat(html).contains("pesticide-trace");
        assertThat(html).contains("system-users");
    }

    @Test
    @DisplayName("warehouse role access does not include sales finance boss or system pages")
    void warehouseRoleOnlyGetsWarehousePages() throws Exception {
        String html = dashboardHtml();
        int warehouseStart = html.indexOf("ROLE_WAREHOUSE:");
        int purchaseStart = html.indexOf("ROLE_PURCHASE:");

        assertThat(warehouseStart).isGreaterThan(0);
        assertThat(purchaseStart).isGreaterThan(warehouseStart);

        String warehouseBlock = html.substring(warehouseStart, purchaseStart);
        assertThat(warehouseBlock)
                .contains("dashboard")
                .contains("inventory-inbound")
                .contains("inventory-fifo-outbound")
                .contains("inventory-expiry")
                .contains("inventory-damage")
                .contains("inventory-check")
                .contains("pesticide-trace")
                .contains("notifications");
        assertThat(warehouseBlock)
                .doesNotContain("sales-order")
                .doesNotContain("purchase-order")
                .doesNotContain("finance-ar")
                .doesNotContain("boss-dashboard")
                .doesNotContain("system-users");
    }

    @Test
    @DisplayName("boss role receives the same front-end page access as admin")
    void bossRoleGetsAllPagesLikeAdmin() throws Exception {
        String html = dashboardHtml();

        assertThat(html).contains("ROLE_ADMIN: ALL_PAGE_IDS");
        assertThat(html).contains("ROLE_BOSS: ALL_PAGE_IDS");
        assertThat(html).contains("currentRoles.indexOf('ROLE_ADMIN') >= 0 || currentRoles.indexOf('ROLE_BOSS') >= 0");
    }
}
