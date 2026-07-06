# 农资化肥经销管理系统 v2.0

> 《高级软件设计实践》课程项目 —— 覆盖从需求工程到系统实现的完整软件开发生命周期。
> 基于 CrewAI 多智能体框架完成 A1–A6 六阶段需求工程流程，
> 采用 Java 11 Servlet + JDBC + H2/MySQL + 单页应用前端实现农资化肥经销管理系统。
> 
> **当前版本: v2.0 (BL-20260622-01 基线实现)**

## 📁 目录结构

```
FinalProject/
├── requirements/                    # 需求工程（需求获取与分析）
│   ├── knowledge_base/              # 领域知识库（访谈记录 / wiki / 基线）
│   │   ├── raw/notes/               # A1 五角色原始需求记录
│   │   └── wiki/baselines/          # 基线文档（SRS / RTM / 验证报告）
│   ├── docs/agents/                 # A1–A6 智能体定义与输出
│   ├── src/                         # Python 智能体源码（CrewAI）
│   │   ├── agents/                  # 六阶段智能体 + 五角色 interview agents
│   │   └── web/                     # Flask Web 控制台
│   └── scripts/                     # 构建 / 生成脚本
│
├── system/                          # 系统开发（农资化肥经销管理系统）
│   ├── frontend/
│   │   └── index.html               # 单页应用前端（≈950行，71KB）
│   └── java-backend/                # Java Web 后端
│       ├── pom.xml                  # Maven 配置
│       └── src/main/
│           ├── java/com/agrimanage/
│           │   ├── servlet/         # 8 个 API Servlet
│           │   ├── filter/          # 认证过滤器
│           │   └── util/            # DB / JSON 工具
│           ├── resources/schema.sql # 完整数据库 Schema + 种子数据
│           └── webapp/WEB-INF/
│
├── .env.example                     # 环境变量示例
├── skills-lock.json                 # Claude Code Skills 注册
└── README.md
```

## 🧱 技术栈

| 层 | 技术 |
|---|---|
| 需求工程 | Python / CrewAI / DeepSeek |
| Web 控制台 | Flask |
| 后端 API | Java 11+ / Servlet 4.0 / JDBC / H2 (dev) / MySQL (prod) |
| 前端 | 单页应用 HTML/CSS/JS / Fetch API |
| 构建 | Maven |

## 🏗️ 架构 (v2.0)

```
system/java-backend/src/main/java/com/agrimanage/
├── util/
│   ├── DBUtil.java          # 数据库连接池 (H2/MySQL双模)
│   ├── JsonUtil.java        # JSON序列化 + CORS
│   └── AuditUtil.java       # 审计日志工具 (新增)
├── filter/
│   └── AuthFilter.java      # 会话认证过滤器
├── service/                 # 业务服务层 (新增，v2.0)
│   ├── InventoryService.java    # 入库/FIFO/效期/盘点/库位管理
│   ├── SalesService.java        # 信用检查/价格策略/促销/退货质检
│   ├── PurchaseService.java     # 供应商评分/采购计划/分批入库/市场价监控
│   ├── FinanceService.java      # 多税率/账龄/移动加权成本/双口径利润
│   ├── DashboardService.java    # 老板看板/ABC客户/回款率/周转分析
│   ├── ApprovalService.java     # 审批工作流 (FIFO覆盖/额度/解锁/折扣)
│   └── NotificationService.java # 消息通知/广播
└── servlet/
    ├── ApiBaseServlet.java  # 基类: JSON/会话/角色/JSON Body解析
    ├── AuthServlet.java     # /api/auth/*
    ├── DashboardServlet.java# /api/dashboard/* + /api/dashboard/boss
    ├── InventoryServlet.java# /api/inventory/* (扩展14个端点)
    ├── SalesServlet.java    # /api/sales/* (扩展7个端点)
    ├── PurchaseServlet.java # /api/purchase/* (扩展9个端点)
    ├── FinanceServlet.java  # /api/finance/* (扩展8个端点)
    ├── ApprovalServlet.java # /api/approvals/* (新增审批中心)
    └── SettingsServlet.java # /api/settings/*
```

## 🚀 快速开始

### 1. 前端（浏览器直接打开）

```bash
cd system/frontend
# 直接双击 index.html 或在浏览器打开
# 或用 HTTP 服务器：
python -m http.server 8080
```

登录凭据：`admin` / `123456`（或其他角色账号如 `boss`, `sales01`, `whmanager`, `purchase01`, `finance01`，密码同为 `123456`）

### 2. Java 后端

```bash
cd system/java-backend

# 开发模式（H2 内存数据库，无需安装 MySQL）
mvn jetty:run
# 访问 http://localhost:8080

# 生产部署
mvn clean package
# 将 target/agri-management.war 部署到 Tomcat / Jetty
```

如需使用 MySQL，启动时指定参数：
```bash
mvn jetty:run -Ddb.mode=mysql -Ddb.url=jdbc:mysql://localhost:3306/agrimanage -Ddb.user=root -Ddb.pass=yourpass
```

### 3. Python 智能体（需求工程）

```bash
cd requirements
pip install crewai flask openai
cp ../.env.example ../.env  # 填入 DeepSeek API Key
python src/web/app.py        # 启动 Web 控制台 → http://127.0.0.1:5002
```

## 🔐 角色与权限

| 角色 | 账号 | 可访问模块 |
|------|------|-----------|
| 系统管理员 | `admin` | 全部：看板 / 库存 / 销售 / 采购 / 财务 / 设置 |
| 老板 | `boss` | 看板 / 销售概览 / 采购概览 / 财务概览 / 设置 |
| 库管 | `whmanager` / `whstaff` | 看板 / 库存管理 / 采购入库 |
| 业务员 | `sales01` / `sales02` | 看板 / 销售管理（客户 / 订单 / 退货） |
| 采购主管 | `purchase01` | 看板 / 采购管理（供应商 / 采购单 / 质检） |
| 财务主管 | `finance01` / `finance02` | 看板 / 财务管理（应收 / 补贴 / 利润分析） |

## 📋 需求工程流程

```
A1 多角色访谈 ──▶ A2 六维质量分析 ──▶ A3 UML 建模
  (库管/业务员/        ↑ 回退反馈           │
   采购/财务/老板)      │                    ▼
                      ┌─ A4 SRS 文档生成 (IEEE 830)
                      │     │
                      │     ▼
                      └─ A5 需求验证 ──▶ A6 需求基线 (CCB + RTM)
```

基线版本：BL-20260622-01 · 49 条需求 · 5 个涉众角色 · 4 个业务模块

## 🆕 v2.0 更新内容 (基于 coding plan + v2缺陷分析报告)

### 基础治理
- 统一 UTF-8 编码，修复 `schema.sql` H2 初始化兼容性
- 新增 10 张业务表: `approvals`, `credit_applications`, `promotions`, `price_strategies`, `check_tasks`, `notifications`, `report_tasks`, `purchase_batches`, `supplier_scores`, `market_prices`, `cost_ledger`, `pesticide_traces`
- 新增业务服务层 (7个Service类) 解耦 Servlet 与数据库操作
- 全操作审计日志 (`audit_logs` 记录操作人/角色/参数/前后状态/业务单号)
- JSON Body 解析支持 (兼容表单参数与 JSON 请求体)

### 库存管理 P0/P1
- 含水率按 SKU 配置，引用国标 (GB/T 2440-2017 尿素优等品≤0.5%)
- 三档含水率处理规则: ≤国标→合格入库, 超标≤125%→降级接收, >125%→拒收
- FIFO 出库规则: 生产日期 ASC → 入库时间 ASC → 批次号 ASC
- FIFO 覆盖需主管审批 (审批中心)
- 效期 ≤90天黄色预警 + 促销清单, ≤30天红色锁定拦截所有出库
- 盘点任务: 日盘随机 8-10 库位 (优先 A 区 + ≤90天批次)
- 差异 ≥5袋或 ≥500元触发临时盘点, ≥10袋或 ≥500元发主管审批
- 消防通道库位禁放标记
- 24小时未提货自动解锁

### 销售、采购、财务闭环
- 客户2秒查询、历史三次成交价、扫码开单
- 促销自动计算、赠品出库单
- 赊销分级拦截: 逾期>210天禁止, 180-210天审批, 超限可申请临时额度
- 退货: 业务员申请 → 库管质检 → 合格入库/部分合格/报废 → 红字冲抵应收
- 农时采购计划 + 动态提前期 (春耕45天/夏季追肥30天/秋播40天/冬储60天)
- 供应商双阶段评分权重 (筛选 vs 绩效)
- 分批入库与付款计划、质检不合格退货预警
- 采购进度看板: 延迟3天预警、数量差异±5%预警
- 多税率自动拆分、应收账龄180/210天规则
- 移动加权平均成本核算、补贴台账
- 利润分析双口径 (含补贴/扣补贴)

### 老板看板
- 当日销售额、实时回款率、库存资金占用、区域销售、业务员排名
- 赊销风险、库存周转、ABC客户分级
- 刷新周期默认30分钟、支持手动刷新

### API 新增端点 (19个)
`POST /api/inventory/outbound/recommend`,
`POST /api/inventory/expiry/run`,
`POST /api/inventory/check/tasks`,
`GET /api/inventory/available`,
`POST /api/inventory/fire-lane`,
`POST /api/inventory/auto-unlock`,
`POST /api/sales/credit-applications`,
`POST /api/sales/returns/inspection`,
`POST /api/sales/price/calculate`,
`GET /api/sales/customers/{id}/prices`,
`POST /api/purchase/orders/{id}/batches`,
`POST /api/purchase/plans`,
`POST /api/purchase/inspections`,
`POST /api/purchase/market-prices`,
`GET /api/purchase/dashboard`,
`GET /api/finance/ar/aging`,
`GET /api/finance/cost/{id}`,
`GET /api/dashboard/boss`,
`GET|POST /api/approvals/*` (审批中心)

## 📄 License

课程作业，仅供学习交流。
