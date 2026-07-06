# 农资化肥经销管理系统排查与稳定化 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use `superpowers:subagent-driven-development` (recommended) or `superpowers:executing-plans` to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking. 每个任务必须先验证/复现，再修复，再运行指定测试；允许多轮迭代直到本地启动、数据库持久化、角色协同、核心功能读写全部通过。

**Goal:** 排查并修复当前 Spring Boot 农资化肥经销管理系统在本地 MySQL 启动、数据持久化、角色权限、跨部门审批/通知/报表协同、各模块数据库读写方面的问题。

**Architecture:** 保持现有 Spring Boot + Maven + MySQL + Flyway + JPA + 静态单页前端结构。所有接口仍由 `interfaces/rest` interface 层定义，`adapter/web` Controller 实现，`interfaces/service` service 接口承接业务能力，`application/service/impl` 实现业务逻辑，`infrastructure/persistence` 负责实体与 Repository。

**Tech Stack:** Java 17, Spring Boot 3.2.1, Maven 3.9.9, MySQL 8.0, Flyway, Spring Data JPA, Spring Security JWT, vanilla HTML/CSS/JS.

## Global Constraints

- 固定本地启动命令为：
  ```bat
  set JAVA_HOME=C:\Users\26851\.jdks\corretto-17.0.11 && set PATH=%JAVA_HOME%\bin;D:\maven399\bin;%PATH% && cd C:\Users\26851\Desktop\FinalProject\system\backend && mvn spring-boot:run -DskipTests
  ```
- 默认本地数据库必须使用 MySQL `agri_manage`，不能误切到 H2 内存库。
- 本地 MySQL 数据重启后必须保留，除非执行者明确运行了 drop/truncate/clean 类命令。
- 不允许使用 `spring.jpa.hibernate.ddl-auto=create/create-drop`。
- Flyway 迁移必须同时兼容 H2 测试环境和 MySQL 本地环境。
- 不允许为了让功能显示正常而只在前端写假数据；页面展示必须来自真实 API，API 必须真实读写数据库。
- 通知已读只更新状态，不删除记录；通知状态按用户隔离。
- 老板审批中心必须能看到各部门提交的待审批请求和已处理记录；审批动作必须更新业务状态、审批状态、通知状态、审计日志。
- 报表导出必须包含真实业务行，不能只有报表名称和导出时间。
- 每轮修复后必须运行至少一组针对性测试；最终运行 `mvn test` 和 `mvn -q -DskipTests package`。

---

## File Responsibility Map

- `system/backend/src/main/resources/application.yml`
  - 确认默认 profile、MySQL 连接、JPA ddl、Flyway 策略。
- `system/backend/src/main/resources/db/migration/*.sql`
  - 数据库结构与演示数据。重点检查 V1-V6 是否 H2/MySQL 双兼容、是否会导致重启数据被覆盖。
- `system/backend/src/main/java/com/agrimanage/interfaces/rest/*Api.java`
  - 所有 HTTP 接口定义；前端路径必须能在这里找到对应接口。
- `system/backend/src/main/java/com/agrimanage/adapter/web/*Controller.java`
  - Controller 实现；不能返回“接口未实现或前端路径未对齐”的业务路径。
- `system/backend/src/main/java/com/agrimanage/interfaces/service/*.java`
  - service interface 层；Controller 只能调用 interface，不直接越层操作 Repository。
- `system/backend/src/main/java/com/agrimanage/application/service/impl/*.java`
  - 业务规则与事务；重点检查审批、通知、销售退货、财务应收、老板解锁、报表导出。
- `system/backend/src/main/java/com/agrimanage/infrastructure/persistence/entity/*.java`
  - 实体字段与 SQL 表结构对齐。
- `system/backend/src/main/java/com/agrimanage/infrastructure/persistence/repository/*.java`
  - Repository 查询方法；重点补充按用户、按状态、按筛选条件查询。
- `system/backend/src/main/resources/static/pages/*.html`
  - 页面路径、API 调用、字段名、角色展示逻辑。
- `system/backend/src/main/resources/static/js/api.js`
  - 统一 API 请求、错误提示、下载逻辑、分页 unwrap。
- `system/backend/src/test/java/com/agrimanage/application/*Test.java`
  - 服务级测试：验证业务状态变化和数据库读写。
- `system/backend/src/test/java/com/agrimanage/adapter/web/*Test.java`
  - Controller/前端适配测试：验证路径、下载响应、fallback。
- `system/backend/src/test/java/com/agrimanage/integration/*Test.java`
  - 端到端业务闭环测试。
- `system/backend/DATABASE.md`
  - 补充本地 MySQL 查看、启动、清理、修复 Flyway 的说明。

---

## Task 1: 固定启动方式与数据库持久化基线

**Files:**
- Modify: `system/backend/src/main/resources/application.yml`
- Modify: `system/backend/DATABASE.md`
- Test: `system/backend/src/test/java/com/agrimanage/AgriManageApplicationTest.java`

**Interfaces:**
- Consumes: 本地 MySQL `agri_manage`
- Produces: 可重复启动且不会清空数据的运行基线

- [ ] **Step 1: 记录并使用用户指定启动命令**

在 `DATABASE.md` 写入：

```markdown
## 本地启动命令

```bat
set JAVA_HOME=C:\Users\26851\.jdks\corretto-17.0.11 && set PATH=%JAVA_HOME%\bin;D:\maven399\bin;%PATH% && cd C:\Users\26851\Desktop\FinalProject\system\backend && mvn spring-boot:run -DskipTests
```

该命令使用 `application.yml` 中默认 `local-mysql` profile，数据库为 MySQL `agri_manage`。
```

- [ ] **Step 2: 检查 `application.yml`**

确认存在以下配置：

```yaml
spring:
  profiles:
    active: local-mysql
---
spring:
  config:
    activate:
      on-profile: local-mysql
  datasource:
    url: jdbc:mysql://${MYSQL_HOST:localhost}:${MYSQL_PORT:3306}/${MYSQL_DATABASE:agri_manage}?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai
    username: ${MYSQL_USER:agri}
    password: ${MYSQL_PASSWORD:agri123456}
  jpa:
    hibernate:
      ddl-auto: none
  flyway:
    enabled: true
    baseline-on-migrate: true
```

如果发现 `ddl-auto: create` 或 `create-drop`，改为 `none`。

- [ ] **Step 3: 查询 MySQL 当前 Flyway 状态**

Run:

```bat
"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -uagri -pagri123456 -D agri_manage -e "SELECT installed_rank, version, description, script, success FROM flyway_schema_history ORDER BY installed_rank;"
```

Expected:

```text
version 1..6 success=1
```

如果看到 `version=6 success=0`，执行：

```bat
"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -uagri -pagri123456 -D agri_manage -e "DELETE FROM flyway_schema_history WHERE version='6' AND success=0;"
```

- [ ] **Step 4: 验证重启数据不会清空**

Run before restart:

```bat
"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -uagri -pagri123456 -D agri_manage -e "SELECT COUNT(*) AS customers FROM customers; SELECT COUNT(*) AS approvals FROM approval_flows; SELECT COUNT(*) AS sales_orders FROM sales_orders;"
```

Run:

```bat
set JAVA_HOME=C:\Users\26851\.jdks\corretto-17.0.11 && set PATH=%JAVA_HOME%\bin;D:\maven399\bin;%PATH% && cd C:\Users\26851\Desktop\FinalProject\system\backend && mvn spring-boot:run -DskipTests
```

Stop with `Ctrl+C`, then run the same SQL count again.

Expected:

```text
customers / approvals / sales_orders count after restart >= before restart
```

- [ ] **Step 5: Add regression note**

在 `DATABASE.md` 写入：

```markdown
## 重启后数据清空排查

1. 确认启动日志显示 profile 为 `local-mysql`。
2. 确认日志中的数据库为 `jdbc:mysql://localhost:3306/agri_manage`。
3. 确认 `spring.jpa.hibernate.ddl-auto=none`。
4. 确认没有执行 `flyway clean`、`DROP DATABASE`、`TRUNCATE`。
5. 如果只是演示数据没有新增，检查 Flyway 是否已经执行到 V6。
```

---

## Task 2: Flyway 迁移兼容性与样例数据稳定性

**Files:**
- Modify: `system/backend/src/main/resources/db/migration/V6__demo_workflow_reports_data.sql`
- Test: `system/backend/src/test/java/com/agrimanage/application/ApprovalCenterSeedDataTest.java`
- Test: `system/backend/src/test/java/com/agrimanage/application/ReportDownloadServiceContentTest.java`

**Interfaces:**
- Consumes: Flyway migrations V1-V6
- Produces: H2/MySQL 双兼容样例数据

- [ ] **Step 1: 查找 MySQL 不兼容 SQL**

Run:

```bat
cd C:\Users\26851\Desktop\FinalProject
rg "DATEADD|MERGE INTO|ON DUPLICATE|INSERT IGNORE|BOOLEAN|TRUE|FALSE" system/backend/src/main/resources/db/migration
```

Rules:

- `DATEADD('DAY',...)` 不允许出现在需要 MySQL 执行的迁移中。
- `INSERT IGNORE` 当前 H2 MySQL mode 与 MySQL 都可用，可以保留。
- `TRUE/FALSE` 当前 H2 MySQL mode 与 MySQL 都可用，可以保留。

- [ ] **Step 2: 修复 V6 时间函数**

若存在：

```sql
DATEADD('DAY', -1, CURRENT_TIMESTAMP)
```

改为：

```sql
CURRENT_TIMESTAMP
```

若存在：

```sql
DATEADD('DAY', -35, CURRENT_DATE)
```

改为：

```sql
CURRENT_DATE
```

业务上的逾期天数使用 `aging_days=35` 表达，不依赖数据库日期函数。

- [ ] **Step 3: 运行 H2 迁移测试**

Run:

```bat
cd C:\Users\26851\Desktop\FinalProject\system\backend
mvn -Dtest=ApprovalCenterSeedDataTest,ReportDownloadServiceContentTest test
```

Expected:

```text
BUILD SUCCESS
Tests run: 2, Failures: 0, Errors: 0
```

- [ ] **Step 4: 运行 MySQL 启动验证**

Run:

```bat
set JAVA_HOME=C:\Users\26851\.jdks\corretto-17.0.11 && set PATH=%JAVA_HOME%\bin;D:\maven399\bin;%PATH% && cd C:\Users\26851\Desktop\FinalProject\system\backend && mvn spring-boot:run -DskipTests
```

Expected logs:

```text
The following 1 profile is active: "local-mysql"
Database: jdbc:mysql://localhost:3306/agri_manage (MySQL 8.0)
Tomcat started on port 8080
Started AgriManageApplication
```

---

## Task 3: 角色账号、菜单与接口权限全量核验

**Files:**
- Modify: `system/backend/src/main/resources/static/pages/dashboard.html`
- Modify: `system/backend/src/main/java/com/agrimanage/infrastructure/security/CustomUserDetailsService.java`
- Modify: `system/backend/src/main/java/com/agrimanage/infrastructure/config/SecurityConfig.java`
- Test: `system/backend/src/test/java/com/agrimanage/application/AuthLoginSeedTest.java`
- Test: `system/backend/src/test/java/com/agrimanage/application/RoleAccessServiceTest.java`
- Test: `system/backend/src/test/java/com/agrimanage/adapter/web/DashboardRoleNavigationTest.java`

**Interfaces:**
- Consumes: users, roles, user_roles
- Produces: 不同角色登录后显示不同模块，admin 显示全部模块

- [ ] **Step 1: 核对测试账号**

Run:

```bat
"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -uagri -pagri123456 -D agri_manage -e "SELECT u.username, GROUP_CONCAT(r.name) roles FROM users u LEFT JOIN user_roles ur ON ur.user_id=u.id LEFT JOIN roles r ON r.id=ur.role_id GROUP BY u.id, u.username ORDER BY u.username;"
```

Expected contains:

```text
admin      ROLE_ADMIN
boss       ROLE_BOSS
sales01    ROLE_SALESMAN
whmanager  ROLE_WAREHOUSE
purchase01 ROLE_PURCHASE
finance01  ROLE_FINANCE
```

所有账号密码必须为：

```text
123456
```

- [ ] **Step 2: 写角色菜单测试**

在 `DashboardRoleNavigationTest` 保证以下断言：

```java
assertThat(adminMenu).contains("boss-dashboard", "inventory-inbound", "sales-order", "purchase-order", "finance-ar", "approval", "audit");
assertThat(warehouseMenu).contains("inventory-inbound", "inventory-fifo-outbound", "inventory-expiry", "inventory-damage", "inventory-check", "pesticide-trace");
assertThat(warehouseMenu).doesNotContain("finance-ar", "boss-dashboard");
assertThat(bossMenu).contains("boss-dashboard", "approval", "reports", "audit", "notifications");
assertThat(salesMenu).contains("sales-customer", "sales-order", "sales-price-simulator", "sales-credit", "sales-return");
```

- [ ] **Step 3: Run tests**

```bat
cd C:\Users\26851\Desktop\FinalProject\system\backend
mvn -Dtest=AuthLoginSeedTest,RoleAccessServiceTest,DashboardRoleNavigationTest test
```

Expected:

```text
BUILD SUCCESS
```

- [ ] **Step 4: Manual browser checklist**

登录每个账号：

```text
admin / 123456
boss / 123456
sales01 / 123456
whmanager / 123456
purchase01 / 123456
finance01 / 123456
```

Expected:

- `admin` 展示全部功能。
- `boss` 展示老板看板、审批中心、报表、审计、通知。
- `whmanager` 只展示库存/仓库/农药流向相关功能。
- `sales01` 只展示销售相关功能与通知。
- `purchase01` 只展示采购相关功能与通知。
- `finance01` 展示财务、审批、审计、通知。

---

## Task 4: 审批中心跨部门协同闭环

**Files:**
- Modify: `system/backend/src/main/java/com/agrimanage/application/service/impl/ApprovalServiceImpl.java`
- Modify: `system/backend/src/main/java/com/agrimanage/application/service/impl/CreditServiceImpl.java`
- Modify: `system/backend/src/main/java/com/agrimanage/application/service/impl/PurchaseOrderServiceImpl.java`
- Modify: `system/backend/src/main/resources/static/pages/approval.html`
- Test: `system/backend/src/test/java/com/agrimanage/application/ApprovalWorkflowIntegrationTest.java`
- Test: `system/backend/src/test/java/com/agrimanage/application/ApprovalCenterSeedDataTest.java`

**Interfaces:**
- `GET /api/approvals/pending`
- `GET /api/approvals?status=APPROVED,REJECTED,CANCELLED`
- `POST /api/approvals/{id}/approve`
- `POST /api/approvals/{id}/reject`

- [ ] **Step 1: Reproduce boss approval center**

Login `boss/123456`.

Open:

```text
审批中心
```

Expected:

- 待审批至少显示：
  - `大额赊销申请：郑州绿丰合作社`
  - `大额采购审批：春耕尿素备货`
- 已审批/记录至少显示：
  - `赊销审批已通过：豫北种植大户王建国`
  - `成本调整驳回：供应商临时加价`

- [ ] **Step 2: Write failing approval workflow test if missing**

Test content:

```java
@Test
void approvingCreditApplicationUpdatesFlowTaskBusinessAndAudit() {
    loginAs("boss", "ROLE_BOSS");

    ApprovalResponse pending = approvalService.listPending(0, 20).getContent().stream()
            .filter(item -> "CREDIT_APPLICATION".equals(item.getBusinessType()))
            .findFirst()
            .orElseThrow();

    approvalService.approve(pending.getId(), new ApprovalActionRequest("同意测试审批"));

    ApprovalResponse approved = approvalService.getById(pending.getId());
    assertThat(approved.getStatus()).isEqualTo("APPROVED");
    assertThat(approved.getTasks()).allMatch(task -> !"PENDING".equals(task.getStatus()));
    assertThat(creditApplicationRepository.findById(Long.valueOf(approved.getBusinessId())).orElseThrow().getStatus())
            .isEqualTo("APPROVED");
    assertThat(auditLogRepository.findAll()).anyMatch(log ->
            "APPROVAL".equals(log.getBusinessType()) && "APPROVE".equals(log.getAction()));
}
```

- [ ] **Step 3: Implement minimal fix**

In `ApprovalServiceImpl.approve` ensure:

```java
currentTask.setStatus("APPROVED");
currentTask.setDecidedAt(LocalDateTime.now());
taskRepository.save(currentTask);
recordAction(currentTask.getId(), "APPROVE", currentTask.getComment(), username);

if (flow.getCurrentStep() + 1 >= flow.getTotalSteps()) {
    flow.setStatus("APPROVED");
    flow.setCurrentStep(flow.getTotalSteps());
    flow.setUpdatedAt(LocalDateTime.now());
    flowRepository.save(flow);
    applyApprovedAction(id);
}
```

In `applyApprovedAction` ensure:

```java
if ("CREDIT_APPLICATION".equals(businessType)) {
    approveCreditApplication(Long.valueOf(businessId), getCurrentUsername());
}
```

- [ ] **Step 4: Run tests**

```bat
mvn -Dtest=ApprovalWorkflowIntegrationTest,ApprovalCenterSeedDataTest test
```

Expected:

```text
BUILD SUCCESS
```

---

## Task 5: 通知中心用户隔离与红点状态

**Files:**
- Modify: `system/backend/src/main/java/com/agrimanage/application/service/impl/NotificationServiceImpl.java`
- Modify: `system/backend/src/main/resources/static/pages/notifications.html`
- Modify: `system/backend/src/main/resources/static/pages/dashboard.html`
- Test: `system/backend/src/test/java/com/agrimanage/application/NotificationStatusTest.java`

**Interfaces:**
- `GET /api/notifications`
- `GET /api/notifications/unread-count`
- `POST /api/notifications/read`
- `POST /api/notifications/read-all`

- [ ] **Step 1: Confirm notification rules**

Expected behavior:

- 标记已读后通知仍保留在列表。
- 已读通知显示 `已读` 标签。
- 未读通知显示 `未读` 标签。
- `boss` 标记已读不影响 `sales01`、`finance01`。
- 全部已读后右上角红点消失。

- [ ] **Step 2: Service guard**

In `NotificationServiceImpl.markRead`:

```java
Long currentUserId = getCurrentUserId();
NotificationEntity notification = notificationRepository.findById(id)
        .orElseThrow(() -> BusinessException.notFound("通知", id));
if (!currentUserId.equals(notification.getUserId())) {
    throw BusinessException.forbidden("无权操作其他用户的通知");
}
notification.setIsRead(true);
notificationRepository.save(notification);
```

- [ ] **Step 3: Frontend refresh**

In `notifications.html` after read:

```javascript
await apiPost('/notifications/read', { id: id });
await loadNotifications();
if (typeof updateNotificationBadge === 'function') updateNotificationBadge();
```

In `dashboard.html` unread count:

```javascript
apiGet('/notifications/unread-count').then(function(data) {
  var count = data.count || data.unreadCount || 0;
  var badge = document.getElementById('notifBadge');
  badge.textContent = count;
  badge.style.display = count > 0 ? 'inline-block' : 'none';
});
```

- [ ] **Step 4: Run test**

```bat
mvn -Dtest=NotificationStatusTest test
```

Expected:

```text
BUILD SUCCESS
```

---

## Task 6: 销售退货、赊销与应收同步

**Files:**
- Modify: `system/backend/src/main/java/com/agrimanage/interfaces/dto/ReturnRequest.java`
- Modify: `system/backend/src/main/java/com/agrimanage/interfaces/dto/ReturnItemRequest.java`
- Modify: `system/backend/src/main/java/com/agrimanage/application/service/impl/SalesServiceImpl.java`
- Modify: `system/backend/src/main/java/com/agrimanage/application/service/impl/ReceivableServiceImpl.java`
- Modify: `system/backend/src/main/resources/static/pages/sales-return.html`
- Test: `system/backend/src/test/java/com/agrimanage/application/ReturnRequestCompatibilityTest.java`
- Test: `system/backend/src/test/java/com/agrimanage/application/SalesServiceTest.java`

**Interfaces:**
- `POST /api/sales/returns`
- `GET /api/sales/returns`
- `POST /api/sales/returns/{id}/finance-settle`
- `GET /api/finance/ar/customers`

- [ ] **Step 1: Validate frontend payload compatibility**

Expected JSON from frontend:

```json
{
  "orderId": 1,
  "returnReason": "QUALITY",
  "reason": "QUALITY",
  "isQualityIssue": true,
  "qualityIssue": true,
  "warehouseStatus": "PENDING",
  "remark": "包装破损",
  "items": [
    { "productId": 1, "quantity": 2, "unitPrice": 120 }
  ]
}
```

Backend DTO must accept it:

```java
@JsonIgnoreProperties(ignoreUnknown = true)
public class ReturnRequest {
    @JsonAlias("reason")
    @NotBlank(message = "退货原因不能为空")
    private String returnReason;

    @JsonAlias("qualityIssue")
    private Boolean isQualityIssue;
}
```

- [ ] **Step 2: Add test**

```java
@Test
void frontendReturnPayloadMapsReasonAndQualityIssueFields() throws Exception {
    String json = """
            {
              "orderId": 1,
              "reason": "QUALITY",
              "qualityIssue": true,
              "warehouseStatus": "ACCEPTED",
              "remark": "包装破损，客户退回",
              "items": [
                {"productId": 1, "quantity": 2, "unitPrice": 120}
              ]
            }
            """;

    ReturnRequest request = new ObjectMapper().readValue(json, ReturnRequest.class);

    assertThat(request.getReturnReason()).isEqualTo("QUALITY");
    assertThat(request.getIsQualityIssue()).isTrue();
    assertThat(request.getItems().get(0).getQuantity()).isEqualByComparingTo("2");
}
```

- [ ] **Step 3: Verify finance sync**

Manual flow:

1. Login `sales01/123456`.
2. Create credit sales order.
3. Submit return.
4. Login `finance01/123456`.
5. Open 应收管理.

Expected:

- 退货生成 `sales_returns` 记录。
- 财务结算后应收余额减少或生成红字冲抵记录。
- 客户应收列表刷新后能看到同步结果。

- [ ] **Step 4: Run tests**

```bat
mvn -Dtest=ReturnRequestCompatibilityTest,SalesServiceTest test
```

Expected:

```text
BUILD SUCCESS
```

---

## Task 7: 老板信用解锁与财务应收联动

**Files:**
- Modify: `system/backend/src/main/java/com/agrimanage/application/service/impl/DecisionControlServiceImpl.java`
- Modify: `system/backend/src/main/java/com/agrimanage/application/service/impl/ReceivableServiceImpl.java`
- Modify: `system/backend/src/main/resources/static/pages/boss-dashboard.html`
- Modify: `system/backend/src/main/resources/static/pages/finance-ar.html`
- Test: `system/backend/src/test/java/com/agrimanage/application/BossCreditUnlockSyncTest.java`

**Interfaces:**
- `POST /api/dashboard/boss/credit-unlock`
- `GET /api/finance/ar/customers`
- `POST /api/finance/receivables/freeze-credit`

- [ ] **Step 1: Write/keep sync test**

```java
@Test
void bossCreditUnlockClearsCustomerProfileAndReceivableFreeze() {
    loginAs("boss");

    decisionControlService.creditUnlock(new CreditUnlockRequest(customerId, "老板二次授权", "BOSS_ADMIN_9527"));

    assertThat(creditProfileRepository.findByCustomerId(customerId).orElseThrow().getStatus()).isEqualTo("NORMAL");
    assertThat(receivableService.getByCustomer(customerId).getContent())
            .allMatch(item -> !Boolean.TRUE.equals(item.getFreezeCredit()));
}
```

- [ ] **Step 2: Ensure implementation clears both places**

In `DecisionControlServiceImpl.creditUnlock`:

```java
profile.setStatus("NORMAL");
profile.setUpdatedAt(LocalDateTime.now());
creditProfileRepository.save(profile);
receivableService.unlockCustomerCredit(request.getCustomerId(), request.getUnlockReason());
auditService.log("boss", "CREDIT_UNLOCK", "CUSTOMER", String.valueOf(request.getCustomerId()), request.getUnlockReason(), null);
```

- [ ] **Step 3: Frontend refresh after unlock**

In `boss-dashboard.html` after successful unlock:

```javascript
showToast('信用已解锁', 'success');
await loadBossDashboard();
await loadUnlockCustomers();
```

- [ ] **Step 4: Run test**

```bat
mvn -Dtest=BossCreditUnlockSyncTest test
```

Expected:

```text
BUILD SUCCESS
```

---

## Task 8: 报表导出与审计日志筛选

**Files:**
- Modify: `system/backend/src/main/java/com/agrimanage/application/service/ReportDownloadService.java`
- Modify: `system/backend/src/main/java/com/agrimanage/adapter/web/AuditController.java`
- Modify: `system/backend/src/main/java/com/agrimanage/adapter/web/ReportController.java`
- Modify: `system/backend/src/main/java/com/agrimanage/adapter/web/DecisionControlController.java`
- Modify: `system/backend/src/main/resources/static/pages/audit.html`
- Modify: `system/backend/src/main/resources/static/pages/reports.html`
- Modify: `system/backend/src/main/resources/static/pages/boss-dashboard.html`
- Test: `system/backend/src/test/java/com/agrimanage/application/ReportDownloadServiceContentTest.java`
- Test: `system/backend/src/test/java/com/agrimanage/adapter/web/ExportDownloadControllerTest.java`
- Test: `system/backend/src/test/java/com/agrimanage/application/AuditQueryServiceTest.java`

**Interfaces:**
- `GET /api/audit-logs?username=&startDate=&endDate=&businessType=`
- `GET /api/audit-logs/export?username=&startDate=&endDate=&businessType=`
- `GET /api/dashboard/boss/export`
- `GET /api/reports/inventory`
- `GET /api/reports/sales`
- `GET /api/reports/finance`
- `GET /api/reports/purchase`
- `GET /api/reports/pesticide-trace`

- [ ] **Step 1: Confirm CSV contains actual rows**

`ReportDownloadService.salesReport()` must include:

```text
导出类型,销售报表
订单号,客户ID,业务员,订单日期,总额,优惠,实收,付款方式,赊销,状态
SO-DEMO-9001,...
```

`ReportDownloadService.auditLogs("sales01", null, null, "CREDIT_APPLICATION")` must include:

```text
提交郑州绿丰合作社赊销审批34800元
```

and must not include:

```text
提交56万元春耕采购审批
```

- [ ] **Step 2: Controller must pass filters**

In `AuditApi`:

```java
@GetMapping("/export")
ResponseEntity<byte[]> exportLogs(
        @RequestParam(required = false) String username,
        @RequestParam(required = false) String startDate,
        @RequestParam(required = false) String endDate,
        @RequestParam(required = false) String businessType);
```

In `AuditController`:

```java
return reportDownloadService.auditLogs(
        blankToNull(username),
        parseStart(startDate),
        parseEnd(endDate),
        blankToNull(businessType));
```

- [ ] **Step 3: Frontend download must use query params**

In `audit.html`:

```javascript
apiDownload('/audit-logs/export', auditParams(), 'audit-logs.csv');
```

In `reports.html`:

```javascript
apiDownload('/reports/' + type, reportParams(), type + '-report.csv');
```

- [ ] **Step 4: Run tests**

```bat
mvn -Dtest=ReportDownloadServiceContentTest,ExportDownloadControllerTest,AuditQueryServiceTest test
```

Expected:

```text
BUILD SUCCESS
```

---

## Task 9: API 路径全量对齐与 “No static resource / 接口未实现” 清零

**Files:**
- Modify: `system/backend/src/main/java/com/agrimanage/adapter/web/ApiFallbackController.java`
- Modify: `system/backend/src/main/resources/static/js/api.js`
- Modify: `system/backend/src/main/resources/static/pages/*.html`
- Test: `system/backend/src/test/java/com/agrimanage/adapter/web/ApiFallbackControllerTest.java`
- Test: `system/backend/src/test/java/com/agrimanage/adapter/web/LegacyFrontendControllerTest.java`

**Interfaces:**
- All `/api/**` paths used by frontend pages

- [ ] **Step 1: Extract frontend API paths**

Run:

```bat
cd C:\Users\26851\Desktop\FinalProject
rg "api(Get|Post|Put|Delete|Download)\('/" system/backend/src/main/resources/static/pages system/backend/src/main/resources/static/js -n
```

Create a checklist of every path.

- [ ] **Step 2: Extract backend mappings**

Run:

```bat
rg "@(Get|Post|Put|Delete|Patch)Mapping|@RequestMapping" system/backend/src/main/java/com/agrimanage/interfaces/rest system/backend/src/main/java/com/agrimanage/adapter/web -n
```

Every frontend path must map to an interface method under `interfaces/rest`.

- [ ] **Step 3: Fix missing route in interface layer first**

If frontend calls:

```text
GET /api/purchase/quotes/compare
```

Then add to the relevant API interface:

```java
@GetMapping("/quotes/compare")
ApiResult<List<QuoteCompareResponse>> compareQuotes(@RequestParam Long productId, @RequestParam BigDecimal unitPrice);
```

Then implement in Controller by calling service interface, not repository.

- [ ] **Step 4: Fallback test**

Keep fallback response:

```json
{
  "code": 404,
  "message": "接口未实现或前端路径未对齐: GET /api/..."
}
```

But acceptance requires no normal page operation triggers it.

- [ ] **Step 5: Manual smoke**

Login each role and click every visible menu. Expected:

- No `No static resource api/...`
- No `接口未实现或前端路径未对齐`
- No naked `500`; business errors must be Chinese reason.

---

## Task 10: 模块级真实数据库读写验证

**Files:**
- Test: `system/backend/src/test/java/com/agrimanage/integration/EndToEndBusinessFlowTest.java`
- Test: `system/backend/src/test/java/com/agrimanage/application/InventoryServiceTest.java`
- Test: `system/backend/src/test/java/com/agrimanage/application/PurchaseServiceTest.java`
- Test: `system/backend/src/test/java/com/agrimanage/application/SalesServiceTest.java`
- Test: `system/backend/src/test/java/com/agrimanage/application/PesticideTraceServiceTest.java`

**Interfaces:**
- Inventory, Sales, Purchase, Finance, Boss Dashboard, Pesticide Trace

- [ ] **Step 1: Inventory read/write**

Manual:

1. Login `whmanager/123456`.
2. 入库验收新增一条入库。
3. FIFO 出库推荐。
4. 破损登记。
5. 农药流向查询。

SQL verify:

```bat
"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -uagri -pagri123456 -D agri_manage -e "SELECT COUNT(*) FROM inventory_inbounds; SELECT COUNT(*) FROM inventory_batches; SELECT COUNT(*) FROM inventory_damage_records; SELECT COUNT(*) FROM pesticide_trace_records;"
```

- [ ] **Step 2: Sales read/write**

Manual:

1. Login `sales01/123456`.
2. 客户查询。
3. 价格模拟。
4. 创建销售单。
5. 提交赊销申请。
6. 提交退货申请。

SQL verify:

```bat
"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -uagri -pagri123456 -D agri_manage -e "SELECT COUNT(*) FROM sales_orders; SELECT COUNT(*) FROM sales_credit_applications; SELECT COUNT(*) FROM sales_returns;"
```

- [ ] **Step 3: Purchase read/write**

Manual:

1. Login `purchase01/123456`.
2. 创建采购计划。
3. 创建采购订单。
4. 供应商资质提交。
5. 采购质检。

SQL verify:

```bat
"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -uagri -pagri123456 -D agri_manage -e "SELECT COUNT(*) FROM purchase_plans; SELECT COUNT(*) FROM purchase_orders; SELECT COUNT(*) FROM supplier_qualifications; SELECT COUNT(*) FROM purchase_inspections;"
```

- [ ] **Step 4: Finance read/write**

Manual:

1. Login `finance01/123456`.
2. 应收列表。
3. 回款登记。
4. 发票管理。
5. 返利计算。
6. 补贴台账。
7. 利润分析。

SQL verify:

```bat
"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -uagri -pagri123456 -D agri_manage -e "SELECT COUNT(*) FROM accounts_receivable; SELECT COUNT(*) FROM payment_records; SELECT COUNT(*) FROM invoices; SELECT COUNT(*) FROM rebate_settlements; SELECT COUNT(*) FROM subsidy_records;"
```

- [ ] **Step 5: Run backend integration tests**

```bat
cd C:\Users\26851\Desktop\FinalProject\system\backend
mvn -Dtest=EndToEndBusinessFlowTest,InventoryServiceTest,PurchaseServiceTest,SalesServiceTest,PesticideTraceServiceTest test
```

Expected:

```text
BUILD SUCCESS
```

---

## Task 11: 前端手动回归脚本与缺陷记录模板

**Files:**
- Create/Modify: `system/backend/MANUAL_TEST_CHECKLIST.md`
- Create/Modify: `system/backend/BUG_TRIAGE.md`

**Interfaces:**
- Browser manual testing workflow

- [ ] **Step 1: Create manual checklist**

Write `MANUAL_TEST_CHECKLIST.md`:

```markdown
# 手动测试清单

启动：
set JAVA_HOME=C:\Users\26851\.jdks\corretto-17.0.11 && set PATH=%JAVA_HOME%\bin;D:\maven399\bin;%PATH% && cd C:\Users\26851\Desktop\FinalProject\system\backend && mvn spring-boot:run -DskipTests

访问：
http://localhost:8080

账号：
- admin / 123456
- boss / 123456
- sales01 / 123456
- whmanager / 123456
- purchase01 / 123456
- finance01 / 123456

每个页面检查：
- 页面是否正常加载
- 是否有接口未实现
- 是否有系统内部错误
- 表格是否有真实数据
- 新增/提交是否写入数据库
- 刷新页面后数据是否保留
- 重启服务后数据是否保留
```

- [ ] **Step 2: Create bug triage template**

Write `BUG_TRIAGE.md`:

```markdown
# 缺陷记录模板

## Bug ID

## 登录账号

## 页面路径

## 操作步骤

## 实际结果

## 期望结果

## 浏览器错误

## 后端日志

## 对应 API

## 数据库表与 SQL 验证

## 修复文件

## 测试命令

## 修复结果
```

---

## Task 12: 最终验收与发布前检查

**Files:**
- Modify: `README.md`
- Modify: `system/backend/DATABASE.md`
- Verify: all touched source files

**Interfaces:**
- Full system

- [ ] **Step 1: Full backend tests**

```bat
cd C:\Users\26851\Desktop\FinalProject\system\backend
mvn test
```

Expected:

```text
BUILD SUCCESS
Tests run: >=49, Failures: 0, Errors: 0
```

- [ ] **Step 2: Package**

```bat
cd C:\Users\26851\Desktop\FinalProject\system\backend
mvn -q -DskipTests package
```

Expected:

```text
target/agri-manage-1.0.0-SNAPSHOT.jar exists
```

- [ ] **Step 3: MySQL startup**

```bat
set JAVA_HOME=C:\Users\26851\.jdks\corretto-17.0.11 && set PATH=%JAVA_HOME%\bin;D:\maven399\bin;%PATH% && cd C:\Users\26851\Desktop\FinalProject\system\backend && mvn spring-boot:run -DskipTests
```

Expected:

```text
profile local-mysql
jdbc:mysql://localhost:3306/agri_manage
Tomcat started on port 8080
```

- [ ] **Step 4: Browser acceptance**

Open:

```text
http://localhost:8080
```

Verify:

- 登录所有角色成功。
- 每个角色只显示对应模块。
- 每个可见模块可查询真实数据库数据。
- 每个新增/提交功能能写入 MySQL。
- 重启后数据保留。
- 审批通过/驳回后状态同步改变。
- 通知已读后保留记录，红点刷新。
- 报表下载包含实际业务内容。
- 审计日志筛选后结果变化，导出内容符合筛选条件。
- 无 `No static resource api/...`。
- 无 `接口未实现或前端路径未对齐`。

- [ ] **Step 5: Git diff sanity**

```bat
cd C:\Users\26851\Desktop\FinalProject
git status --short
git diff --stat
```

Expected:

- 本次修复只修改系统相关文件和必要文档。
- 不要误恢复或删除用户已有资料。

---

## Execution Loop For Claude Code

每一轮按以下节奏执行：

1. Pick one failing symptom.
2. Reproduce with command/browser/API/SQL.
3. Add or update one focused test.
4. Run test and confirm it fails for the expected reason.
5. Implement the smallest backend/frontend fix.
6. Run the focused test.
7. Run impacted integration tests.
8. If browser issue, manually retest exact page.
9. Record result in `BUG_TRIAGE.md`.
10. Continue until no known issue remains.

## Current Highest-Risk Areas

1. MySQL migration history: 若 V6 曾失败，需要清理 `flyway_schema_history` 中 `success=0` 的 V6 记录后重新启动。
2. H2/MySQL SQL 差异: 不要在迁移里使用只属于 H2 的 `DATEADD('DAY',...)`。
3. Frontend field mismatch: 退货、破损、采购计划、供应商资质等页面必须与 DTO 字段一致。
4. Approval side effects: 审批状态更新后必须同步业务表，不允许只更新审批表。
5. Notification isolation: 已读必须按当前用户，不允许跨用户修改。
6. Export content: CSV 必须包含真实业务数据，且审计日志导出必须带筛选条件。
7. Database persistence: 本地默认必须是 MySQL，不是 H2 内存库。

## Acceptance Checklist

- [ ] 使用用户指定启动命令可以正常启动。
- [ ] 启动日志显示 `local-mysql` 和 `jdbc:mysql://localhost:3306/agri_manage`。
- [ ] MySQL `flyway_schema_history` V1-V6 均 `success=1`。
- [ ] 重启后用户新增数据不消失。
- [ ] `admin/boss/sales01/whmanager/purchase01/finance01` 均可登录，密码统一 `123456`。
- [ ] 不同角色看到不同功能模块。
- [ ] 老板审批中心有待审批和已处理记录。
- [ ] 审批通过/驳回同步业务状态、通知、审计日志。
- [ ] 通知已读不删除，红点按当前用户刷新。
- [ ] 销售退货不再报“退货原因不能为空”。
- [ ] 老板信用解锁同步财务应收冻结状态。
- [ ] 审计日志筛选有效。
- [ ] 老板看板/报表/审计导出包含真实业务行。
- [ ] 所有可见页面无 `No static resource api/...`。
- [ ] 所有可见页面无 `接口未实现或前端路径未对齐`。
- [ ] `mvn test` 通过。
- [ ] `mvn -q -DskipTests package` 通过。
