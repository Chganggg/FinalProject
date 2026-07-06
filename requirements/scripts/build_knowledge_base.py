"""
============================================================================
 build_knowledge_base.py -- 构建完整 Obsidian 知识库
 Karpathy 四层架构: raw -> summaries -> baselines -> compile.js
============================================================================
"""
import json, os, sys, shutil

if sys.platform == 'win32':
    try: sys.stdout.reconfigure(encoding='utf-8', errors='replace')
    except: pass

BASE = os.path.dirname(os.path.abspath(__file__))

# ============================================================
# Load data
# ============================================================
with open(os.path.join(BASE, 'FirstRound', 'chat_loop_results(2).json'), 'r', encoding='utf-8') as f:
    v1_data = json.load(f)

AGENTS = [
  {"id":"A1-SH-001","name":"库管","role":"仓库管理员","reqs":[
     ("UR-WH-001","化肥批次入库管理（批次号+生产日期+库位编码+质检确认）","P0"),
     ("UR-WH-002","PDA扫码入库/出库/盘点全流程（含离线缓存+语音播报）","P0"),
     ("UR-WH-003","FIFO先进先出智能推荐、批次锁定、非FIFO特批出库","P0"),
     ("UR-WH-004","效期分级预警（90天黄色弹窗+30天红色自动移入待处理区）","P0"),
     ("UR-WH-005","高低库存预警（安全库存天数/最大存量阈值+补货/积压提醒）","P0"),
     ("UR-WH-006","库位编码体系（A-01-02-03格式）与货物精准绑定","P1"),
     ("UR-WH-007","多模式盘点（日盘动碰+月盘/季盘全盘+临时专项+差异审批）","P1"),
     ("UR-WH-008","破损登记与隔离处理（PDA拍照+类型标记+独立出库通道）","P1"),
     ("UR-WH-009","六类核心报表（库存日报/效期预警/出入库明细/盘点差异/库位利用率）","P1"),
     ("UR-WH-010","仓库安全环境监控（温湿度传感器+超标报警+安全检查台账）","P2"),
     ("UR-WH-011","角色权限隔离（操作员vs主管+操作留痕+PDA敏感数据隐藏）","P1")]},
  {"id":"A1-SH-002","name":"业务员","role":"销售专员","reqs":[
     ("UR-SALES-001","农户客户档案与动态信用管理（含赊销额度、信用等级、还款记录）","P0"),
     ("UR-SALES-002","移动端极简销售开单（库存实时校验+信用额度校验+价格自动匹配）","P0"),
     ("UR-SALES-003","多级价格体系（出厂价/批发价/零售价）+客户等级差异化定价","P0"),
     ("UR-SALES-004","客户自动对账单生成与移动端推送确认","P0"),
     ("UR-SALES-005","应收账款账龄分析（30/60/90天）与催收提醒","P0"),
     ("UR-SALES-006","移动端收款与实时核销（扫码/现金录入）","P0"),
     ("UR-SALES-007","促销活动配置（买赠/满减/季节性）+自动计算与活动核销统计","P1"),
     ("UR-SALES-008","销售退货申请与三方审批（主管+质检+财务）+退款冲抵","P1"),
     ("UR-SALES-009","多维销售业绩统计（按时间/产品/客户）+目标达成率实时显示","P1"),
     ("UR-SALES-010","客户回访提醒与短信一键触达+回访效果跟踪","P2")]},
  {"id":"A1-SH-003","name":"采购","role":"采购专员","reqs":[
     ("UR-PUR-001","供应商寻源与资质审核管理（营业执照/生产许可证/质检报告/授权书）","P0"),
     ("UR-PUR-002","基于农时规律的采购计划+销售预测联动+需求滚动预测","P0"),
     ("UR-PUR-003","采购订单生成与分批入库管理（一张订单多次到货+未入库数量追踪）","P0"),
     ("UR-PUR-004","历史价格趋势图（12个月）+全成本分析（商品价+运费+质检+损耗）","P0"),
     ("UR-PUR-005","供应商证照到期提前30天自动预警","P1"),
     ("UR-PUR-006","采购预算分级管控（年度/批次）+超预算分级审批","P1"),
     ("UR-PUR-007","采购合同标准模板+自定义条款","P1"),
     ("UR-PUR-008","到货前3天提醒+质检标准自动调取+质检不合格锁定入库","P1"),
     ("UR-PUR-009","采购退货双场景处理（入库前拒收/入库后退货+红字冲减+费用归集）","P1"),
     ("UR-PUR-010","供应商四维季度绩效评估（价格/及时率/质量/服务）+70分以下淘汰","P1")]},
  {"id":"A1-SH-004","name":"财务","role":"财务专员","reqs":[
     ("UR-FIN-001","应收账款自动生成+账龄分层管理（30/60/90/120天）","P0"),
     ("UR-FIN-002","应收到期N天前短信自动提醒+催收状态批量标记","P0"),
     ("UR-FIN-003","发票全生命周期管理（开具/录入/作废/红冲）+多税率自动匹配","P0"),
     ("UR-FIN-004","批次成本核算（移动加权平均/先进先出）+农资补贴分摊至批次","P0"),
     ("UR-FIN-005","信用额度审批——超期超额强制中止发货流程","P0"),
     ("UR-FIN-006","三单匹配付款（采购订单+入库单+发票自动校验）","P0"),
     ("UR-FIN-007","增值税申报底稿自动生成（分税率汇总进销项）","P1"),
     ("UR-FIN-008","农资补贴台账（申请/审批/到账全程跟踪+一键审计导出）","P1"),
     ("UR-FIN-009","单品/客户/品类多维利润分析+预算偏差对比","P1"),
     ("UR-FIN-010","经销商返利明细与阶梯计提汇总","P1")]},
  {"id":"A1-SH-005","name":"老板","role":"企业所有者/总经理","reqs":[
     ("UR-BOSS-001","移动端经营数据看板（老板驾驶舱）+实时回款vs赊销+异常主动推送","P0"),
     ("UR-BOSS-002","赊销额度刚性控制——老板手动设上限+开单超限强制锁定+特批通道","P0"),
     ("UR-BOSS-003","库存资金占用实时监控（周转天数+积压180天风险+分仓库分品类）","P0"),
     ("UR-BOSS-004","单笔销售成本自动核算+利润贡献分析（按产品/业务员/客户）","P0"),
     ("UR-BOSS-005","应收账款账龄分层预警（30/60/90/120天）+坏账风险前置推送","P0"),
     ("UR-BOSS-006","农药销售记录保存>=2年合规归档（不可篡改、可追溯）","P0"),
     ("UR-BOSS-007","销售同比环比+五维交叉分析（时间/区域/品类/人员/客户灵活组合）","P1"),
     ("UR-BOSS-008","业务员多维绩效排名（销售额30%+回款30%+毛利25%+新客15%）","P1"),
     ("UR-BOSS-009","客户ABC分级+流失客户自动识别（3月无交易）+复购率对比","P1"),
     ("UR-BOSS-010","价格体系刚性管控——客户等级锁定默认价+改价强制审批留痕","P1"),
     ("UR-BOSS-011","数据钻取能力——从汇总看板一键下钻到具体单据/客户/业务员","P1"),
     ("UR-BOSS-012","产品结构分析（引流款vs利润款分层+库存周转对比+现金流压力测试）","P2")]},
]

TOTAL = sum(len(a['reqs']) for a in AGENTS)
P0 = sum(1 for a in AGENTS for r in a['reqs'] if r[2]=='P0')
P1 = sum(1 for a in AGENTS for r in a['reqs'] if r[2]=='P1')
P2 = sum(1 for a in AGENTS for r in a['reqs'] if r[2]=='P2')

def w(path, content):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        f.write(content)

# ============================================================
# 1. BL-20260605-01: 补充 SRS-初稿.md
# ============================================================
BL1 = os.path.join(BASE, 'wiki', 'baselines', 'BL-20260605-01')
os.makedirs(BL1, exist_ok=True)

srs_v1 = """# 软件需求规格说明书（SRS 初稿）

**遵循标准**：GB/T 9385-2008、IEEE 830

## 文档头部信息
| 项目项 | 内容 |
| ---- | ---- |
| 文档名称 | 软件需求规格说明书（SRS 初稿） |
| 项目名称 | 农资化肥经销管理系统 |
| 项目编号 | 04 |
| 文档版本 | V0.5.0（初稿） |
| 基线版本 | BL-20260605-01 |
| 编制人 | 张成长 |
| 编制日期 | 2026-06-05 |
| 密级 | 内部 |

### 修订历史记录
| 版本号 | 修订日期 | 修订人 | 修订类型 | 修订内容简述 |
| ---- | ---- | ---- | ---- | ---- |
| V0.5.0 | 2026-06-05 | 张成长 | 新建 | 基于v1第一轮涉众原始陈述，编写SRS初稿 |

---

# 1 引言

## 1.1 编制目的
本文档为**农资化肥经销管理系统**的软件需求规格说明书初稿，基于v1阶段（第一次描述·原始陈述）5个涉众角色的50轮自由对话提取而成。
本文档作为后续v2协调和正式SRS的基础依据。

## 1.2 文档范围
### 包含范围
1. 5个涉众角色（库管、业务员、采购、财务、老板）的原始需求陈述
2. 初步识别的功能需求点和非功能约束
3. 基本用户角色定义

### 排除范围
1. 详细接口规范（待v2协调后补充）
2. 精确的非功能指标（待v2协商后量化）
3. 数据字典和E-R图（待正式SRS补充）

## 1.3 术语、缩略语与定义
| 术语/缩略语 | 全称 | 定义说明 |
| ---- | ---- | ---- |
| SRS | Software Requirements Specification | 软件需求规格说明书 |
| FIFO | First In First Out | 先进先出（库存管理原则） |
| PDA | Personal Digital Assistant | 手持数据终端（仓库扫码设备） |
| UR | User Requirement | 用户原始需求 |
| v1 | Version 1 | 第一次描述·原始陈述阶段 |
| v2 | Version 2 | 第二次描述·初步协调与澄清阶段 |

## 1.4 业务背景概述
农资化肥经销管理系统面向化肥经销商日常运营，覆盖化肥和农药的采购入库、销售出库、库存管理、财务管理、经营决策五大业务域。
本SRS初稿基于5个涉众在v1阶段的自由对话记录，处步梳理系统需承载的核心业务能力。

---

# 2 总体描述

## 2.1 产品概述
本系统旨在为化肥经销企业提供一体化管理平台，解决库存账实不符、赊销回款困难、采购决策靠经验、财务管理手工化、经营数据不透明等核心痛点。

### 系统架构图（初稿）
```mermaid
flowchart TD
    subgraph 用户层
        C1[PC端-管理后台]
        C2[移动端-业务员APP]
        C3[PDA-仓库手持终端]
    end
    subgraph 业务层
        S1[库存管理]
        S2[销售管理]
        S3[采购管理]
        S4[财务管理]
        S5[经营决策]
    end
    subgraph 数据层
        DB[(业务数据库)]
    end
    C1 & C2 & C3 --> S1 & S2 & S3 & S4 & S5
    S1 & S2 & S3 & S4 & S5 --> DB
```

## 2.2 用户角色与特征
| 角色名称 | 职责描述 | 操作权限 | 使用频次 | 技能要求 |
| ---- | ---- | ---- | ---- | ---- |
| 库管 | 化肥入库/出库/盘点/预警/安全管理 | 仓库模块全功能 | 每日 | PDA操作、条码扫描 |
| 业务员 | 客户管理/销售开单/收款/业绩统计 | 销售模块+移动端 | 每日 | 手机APP操作 |
| 采购 | 供应商管理/采购计划/订单/成本分析 | 采购模块全功能 | 每日 | 供应商管理经验 |
| 财务 | 应收/发票税务/成本核算/补贴台账 | 财务模块全功能 | 每日 | 会计基础 |
| 老板 | 经营看板/利润监控/绩效排名/风险预警 | 全功能查看+关键审批 | 每日 | 经营管理经验 |

## 2.3 运行环境要求
### 软件环境
- 后端：Java/Spring Boot / Python
- 前端：Vue.js / React
- 移动端：微信小程序 / Android APP
- 数据库：MySQL / PostgreSQL
- PDA：Android系统手持终端

## 2.4 设计与实现约束
1. 技术约束：采用分层架构（Controller-Service-Repository）
2. 合规约束：农药销售记录保存>=2年（法规红线）
3. 接口约束：支持RESTful API，移动端通过HTTPS通信
4. 权限约束：基于RBAC角色权限模型

## 2.5 假设与依赖
1. 所有操作人员具备对应岗位基础操作能力
2. 网络环境满足移动端和PDA的连通性要求
3. 对接的外部系统接口稳定可用

---

# 3 具体需求（初稿）

## 3.1 功能需求

### 3.1.1 模块一：库存管理（库管）
**FR-INV-001 化肥入库管理**
- 优先级：P0
- 参与角色：库管
- 前置条件：采购订单已生成
- 业务流程：扫码读取商品信息 -> 录入批次/生产日期 -> 指定库位编码 -> 质检确认 -> 入库完成
- 业务规则：每批化肥必须有唯一批次号，生产日期和保质期强制录入
- v1来源：库管-Q1/Q2/Q3

**FR-INV-002 化肥出库管理（FIFO）**
- 优先级：P0
- 参与角色：库管
- 前置条件：销售订单已生成
- 业务流程：扫描出库单号 -> 系统FIFO推荐批次/库位 -> 扫码确认取货 -> 库存扣减
- 业务规则：严格遵循FIFO原则，非FIFO出库需主管审批
- v1来源：库管-Q2

**FR-INV-003 库存盘点**
- 优先级：P1
- 参与角色：库管
- 业务流程：生成盘点单 -> PDA逐库位扫码 -> 系统比对差异 -> 生成盘盈亏报表
- v1来源：库管-Q4

**FR-INV-004 库存预警**
- 优先级：P0
- 参与角色：库管
- 业务规则：保质期提前一个月/一周预警；低库存自动补货提示
- v1来源：库管-Q5/Q6

### 3.1.2 模块二：销售管理（业务员）
**FR-SALES-001 客户管理**
- 优先级：P0
- 参与角色：业务员
- 业务流程：建立农户/经销商档案 -> 记录赊销额度 -> 跟踪还款
- v1来源：业务员-Q1/Q2

**FR-SALES-002 销售开单**
- 优先级：P0
- 参与角色：业务员
- 业务流程：选择客户 -> 选择商品 -> 匹配价格 -> 确认赊销/现款 -> 生成订单
- 业务规则：支持多级价格（老客户/经销商/散户差异化）
- v1来源：业务员-Q3/Q4

**FR-SALES-003 收款与对账**
- 优先级：P0
- 参与角色：业务员
- 业务流程：年底自动生成对账单 -> 逐笔核对赊销 -> 确认回款
- v1来源：业务员-Q5/Q6

### 3.1.3 模块三：采购管理（采购）
**FR-PUR-001 采购计划**
- 优先级：P0
- 参与角色：采购
- 业务流程：按农时规律（春耕/夏追/秋播）-> 参考往年同期数据 -> 制定采购计划
- v1来源：采购-Q1/Q2/Q3

**FR-PUR-002 供应商管理**
- 优先级：P0
- 参与角色：采购
- 业务规则：资质审核（营业执照/生产许可证/质检报告）+ 交期跟踪 + 历史价格对比
- v1来源：采购-Q4/Q5

**FR-PUR-003 采购订单与入库**
- 优先级：P0
- 参与角色：采购
- 业务流程：生成采购订单 -> 分批入库 -> 质检确认 -> 入库完成
- v1来源：采购-Q6/Q7

### 3.1.4 模块四：财务管理（财务）
**FR-FIN-001 应收欠款管理**
- 优先级：P0
- 参与角色：财务
- 业务流程：记录赊销 -> 账龄管理 -> 到期催收 -> 短信提醒
- v1来源：财务-Q1/Q2/Q3

**FR-FIN-002 成本核算**
- 优先级：P0
- 参与角色：财务
- 业务规则：按批次核算成本（移动加权平均/先进先出）
- v1来源：财务-Q4

**FR-FIN-003 多税率发票管理**
- 优先级：P0
- 参与角色：财务
- 业务规则：农药/种子/化肥分开核算不同税率
- v1来源：财务-Q5/Q6

### 3.1.5 模块五：经营决策（老板）
**FR-BOSS-001 经营数据看板**
- 优先级：P0
- 参与角色：老板
- 业务规则：实时查看销售额/回款额/欠款/库存资金占用
- v1来源：老板-Q1/Q2/Q3

**FR-BOSS-002 业务员绩效排名**
- 优先级：P1
- 参与角色：老板
- 业务规则：按回款+销售额综合排名
- v1来源：老板-Q6

**FR-BOSS-003 风险预警**
- 优先级：P0
- 参与角色：老板
- 业务规则：赊销额度管控 + 过期库存预警
- v1来源：老板-Q4/Q5

## 3.2 非功能需求
### 3.2.1 性能需求
1. PDA扫码响应：快速响应，不卡顿
2. 支持春耕高峰期大量并发操作

### 3.2.2 安全性需求
1. 身份认证：账号密码认证
2. 权限控制：业务员只能看自己的客户和业绩
3. 农药流向记录完整可追溯

### 3.2.3 易用性需求
1. 手机端操作简单直观
2. PDA界面适配仓库操作习惯

---

# 4 需求基线与变更管理
本文档为v1初稿（BL-20260605-01），v1阶段的需求以自由对话形式表达，尚未标准化编号。
v2阶段（BL-20260622-01）将在此基础上进行跨部门协调、需求标准化和优先级分级。

---

## 附录A 涉众原始对话索引
| 涉众 | v1对话文件 |
|------|-----------|
"""

for name in ['库管','业务员','采购','财务','老板']:
    srs_v1 += f"| {name} | [[../raw/notes/{name}-20260605-需求记录-v1]] |\n"

srs_v1 += """
---

> **归档路径**：`wiki/baselines/BL-20260605-01/SRS-初稿.md`
> **关联文档**：[[需求记录汇总]] | [[需求清单]] | [[溯源矩阵]]
> **下一基线**：[[../BL-20260622-01/SRS-正式版]]
"""

w(os.path.join(BL1, 'SRS-初稿.md'), srs_v1)
print("[OK] BL-20260605-01/SRS-初稿.md")

# ============================================================
# 2. BL-20260622-01: 更新 SRS, 添加 Obsidian wiki-links
# ============================================================
BL2 = os.path.join(BASE, 'wiki', 'baselines', 'BL-20260622-01')

# Update BL2 README to link back to BL1
bl2_readme = open(os.path.join(BL2, 'README.md'), 'r', encoding='utf-8').read()
bl2_readme = bl2_readme.replace(
    'BL-20260605-01',
    '[[../BL-20260605-01/README|BL-20260605-01]]'
)
w(os.path.join(BL2, 'README.md'), bl2_readme)
print("[OK] BL-20260622-01/README.md (Obsidian links added)")

# ============================================================
# 3. Create compile.js (Karpathy Layer 4: Compilation/Validation)
# ============================================================
compile_js = """/**
 * =========================================================================
 *  compile.js -- Obsidian 知识库编译验证脚本
 *  农资化肥经销管理系统（选题04）
 *
 *  Karpathy 四层架构:
 *    Layer 1: raw/          -- 原始需求对话记录
 *    Layer 2: wiki/summaries/ -- UML建模产物、分析总结
 *    Layer 3: wiki/baselines/ -- 基线文档（SRS/RTM/ADR等）
 *    Layer 4: compile.js    -- 知识库编译、验证、索引生成
 *
 *  用法: node compile.js
 *  输出: 验证报告 + 知识库索引 JSON
 * =========================================================================
 */

const fs = require('fs');
const path = require('path');

// ---- 配置 ----
const ROOT = __dirname;
const RAW_DIR = path.join(ROOT, 'raw', 'notes');
const SUMMARIES_DIR = path.join(ROOT, 'wiki', 'summaries');
const BASELINES_DIR = path.join(ROOT, 'wiki', 'baselines');

const EXPECTED_STAKEHOLDERS = ['库管', '业务员', '采购', '财务', '老板'];
const EXPECTED_VERSIONS = ['v1', 'v2'];

// ---- 工具函数 ----
function countFiles(dir, pattern) {
    if (!fs.existsSync(dir)) return 0;
    const files = fs.readdirSync(dir);
    if (pattern) return files.filter(f => f.includes(pattern)).length;
    return files.filter(f => !f.startsWith('.')).length;
}

function getFileSize(filepath) {
    try { return fs.statSync(filepath).size; }
    catch { return 0; }
}

function checkExists(filepath) {
    return fs.existsSync(filepath);
}

// ---- 验证函数 ----
function validateLayer1() {
    console.log('\\n=== Layer 1: raw/notes/ (原始需求记录) ===');
    const results = { passed: 0, failed: 0, details: [] };

    for (const role of EXPECTED_STAKEHOLDERS) {
        for (const ver of EXPECTED_VERSIONS) {
            const date = ver === 'v1' ? '20260605' : '20260622';
            const filename = `${role}-${date}-需求记录-${ver}.md`;
            const filepath = path.join(RAW_DIR, filename);
            const exists = checkExists(filepath);
            const size = getFileSize(filepath);

            const status = exists && size > 1000 ? 'PASS' : (exists ? 'WARN' : 'FAIL');
            if (status === 'PASS') results.passed++;
            else results.failed++;

            const emoji = status === 'PASS' ? '[OK]' : (status === 'WARN' ? '[WARN]' : '[FAIL]');
            console.log(`  ${emoji} ${filename} (${(size/1024).toFixed(1)}KB)`);
            results.details.push({ file: filename, status, size });
        }
    }

    const total = EXPECTED_STAKEHOLDERS.length * EXPECTED_VERSIONS.length;
    console.log(`  Summary: ${results.passed}/${total} passed, ${results.failed} failed`);
    return results;
}

function validateLayer2() {
    console.log('\\n=== Layer 2: wiki/summaries/ (UML建模产物) ===');
    const files = countFiles(SUMMARIES_DIR);
    console.log(`  Files: ${files} (UML models pending for A3 phase)`);
    return { passed: 0, failed: 0, details: [], note: 'UML models pending' };
}

function validateLayer3() {
    console.log('\\n=== Layer 3: wiki/baselines/ (基线文档) ===');
    const results = { passed: 0, failed: 0, details: [] };

    const expectedBaselines = {
        'BL-20260605-01': ['README.md', 'SRS-初稿.md', '需求记录汇总.md', '需求清单.md', '溯源矩阵.md'],
        'BL-20260622-01': ['README.md', 'SRS-正式版.md', '需求清单.md', '需求差异-BL01-BL02.md', '溯源矩阵.md'],
    };

    for (const [bl, files] of Object.entries(expectedBaselines)) {
        console.log(`  ${bl}/`);
        for (const f of files) {
            const fp = path.join(BASELINES_DIR, bl, f);
            const exists = checkExists(fp);
            const size = getFileSize(fp);
            const status = exists && size > 100 ? 'PASS' : 'FAIL';
            if (status === 'PASS') results.passed++;
            else results.failed++;
            const emoji = status === 'PASS' ? '[OK]' : '[FAIL]';
            console.log(`    ${emoji} ${f} (${(size/1024).toFixed(1)}KB)`);
            results.details.push({ baseline: bl, file: f, status, size });
        }
    }

    // Check agents
    const agentsDir = path.join(BASELINES_DIR, 'BL-20260622-01', 'agents');
    const agentFiles = countFiles(agentsDir, 'A1_');
    console.log(`  BL-20260622-01/agents/: ${agentFiles} agent files`);

    console.log(`  Summary: ${results.passed}/${results.passed + results.failed} baseline files passed`);
    return results;
}

function generateIndex() {
    console.log('\\n=== Generating knowledge base index ===');

    const index = {
        project: '农资化肥经销管理系统',
        project_id: '04',
        generated: new Date().toISOString(),
        layers: {
            raw: { path: 'raw/notes/', files: countFiles(RAW_DIR), description: '原始需求对话记录' },
            summaries: { path: 'wiki/summaries/', files: countFiles(SUMMARIES_DIR), description: 'UML建模产物与分析总结' },
            baselines: {
                path: 'wiki/baselines/',
                versions: ['BL-20260605-01', 'BL-20260622-01'],
                description: '基线文档（SRS/RTM/需求差异等）'
            }
        },
        stakeholders: EXPECTED_STAKEHOLDERS,
        total_ur_requirements: 53,
        p0_count: 27,
        p1_count: 23,
        p2_count: 3,
    };

    const indexPath = path.join(ROOT, 'wiki', 'knowledge_index.json');
    fs.writeFileSync(indexPath, JSON.stringify(index, null, 2), 'utf-8');
    console.log(`  Index written to: wiki/knowledge_index.json`);
    return index;
}

function generateObsidianConfig() {
    console.log('\\n=== Generating Obsidian config ===');

    const obsidianDir = path.join(ROOT, '.obsidian');
    if (!fs.existsSync(obsidianDir)) fs.mkdirSync(obsidianDir, { recursive: true });

    // app.json
    const appConfig = {
        "newFileLocation": "folder",
        "newFileFolderPath": "wiki/summaries",
        "attachmentFolderPath": "wiki/attachments",
        "showLineNumber": true,
        "defaultViewMode": "source",
        "livePreview": true
    };
    fs.writeFileSync(path.join(obsidianDir, 'app.json'), JSON.stringify(appConfig, null, 2), 'utf-8');

    // graph.json - 图谱配置
    const graphConfig = {
        "search": "",
        "showTags": true,
        "showAttachments": false,
        "collapse-filter": false,
        "collapse-color-groups": true,
        "colorGroups": [
            { "query": "path:raw", "color": { "a": 1, "rgb": 14719764 } },
            { "query": "path:wiki/baselines", "color": { "a": 1, "rgb": 5263293 } },
            { "query": "path:wiki/summaries", "color": { "a": 1, "rgb": 3401344 } }
        ]
    };
    fs.writeFileSync(path.join(obsidianDir, 'graph.json'), JSON.stringify(graphConfig, null, 2), 'utf-8');

    console.log('  .obsidian/app.json created');
    console.log('  .obsidian/graph.json created');
}

// ---- 主流程 ----
function main() {
    console.log('='.repeat(60));
    console.log('Obsidian Knowledge Base Compilation');
    console.log('Project: 农资化肥经销管理系统 (04)');
    console.log('Architecture: Karpathy 4-Layer');
    console.log('='.repeat(60));

    const l1 = validateLayer1();
    const l2 = validateLayer2();
    const l3 = validateLayer3();
    const index = generateIndex();
    generateObsidianConfig();

    // Final report
    console.log('\\n' + '='.repeat(60));
    console.log('COMPILATION REPORT');
    console.log('='.repeat(60));
    const l1Total = EXPECTED_STAKEHOLDERS.length * EXPECTED_VERSIONS.length;
    console.log(`Layer 1 (raw):       ${l1.passed}/${l1Total} files passed`);
    console.log(`Layer 2 (summaries): ${l2.note || 'OK'}`);
    console.log(`Layer 3 (baselines): ${l3.passed}/${l3.passed + l3.failed} files passed`);
    console.log(`Index:               wiki/knowledge_index.json`);

    const allPassed = l1.failed === 0 && l3.failed === 0;
    console.log(`\\nOverall: ${allPassed ? 'ALL CHECKS PASSED' : 'SOME CHECKS FAILED'}`);
    console.log('='.repeat(60));

    return allPassed ? 0 : 1;
}

process.exit(main());
"""

w(os.path.join(BASE, 'compile.js'), compile_js)
print("[OK] compile.js (Obsidian validation script)")

# ============================================================
# 4. Create Obsidian home note (知识库首页)
# ============================================================
home = """# 农资化肥经销管理系统 — 知识库首页

## 项目信息
- **选题编号**：04
- **涉众平台**：https://210.34.148.101:5000/
- **认证信息**：学号 202321332114 / 姓名 张成长 / 手机 18900224319

## 知识库导航

### Layer 1: 原始需求记录
- [[../raw/notes/库管-20260605-需求记录-v1|库管 v1 原始陈述]]
- [[../raw/notes/库管-20260622-需求记录-v2|库管 v2 第二次描述]]
- [[../raw/notes/业务员-20260605-需求记录-v1|业务员 v1 原始陈述]]
- [[../raw/notes/业务员-20260622-需求记录-v2|业务员 v2 第二次描述]]
- [[../raw/notes/采购-20260605-需求记录-v1|采购 v1 原始陈述]]
- [[../raw/notes/采购-20260622-需求记录-v2|采购 v2 第二次描述]]
- [[../raw/notes/财务-20260605-需求记录-v1|财务 v1 原始陈述]]
- [[../raw/notes/财务-20260622-需求记录-v2|财务 v2 第二次描述]]
- [[../raw/notes/老板-20260605-需求记录-v1|老板 v1 原始陈述]]
- [[../raw/notes/老板-20260622-需求记录-v2|老板 v2 第二次描述]]

### Layer 2: 分析总结
- UML建模产物（待A3阶段生成）

### Layer 3: 基线文档

#### BL-20260605-01（v1 原始陈述）
- [[baselines/BL-20260605-01/README|基线索引]]
- [[baselines/BL-20260605-01/SRS-初稿|SRS 初稿]]
- [[baselines/BL-20260605-01/需求记录汇总|需求记录汇总]]
- [[baselines/BL-20260605-01/需求清单|需求清单]]
- [[baselines/BL-20260605-01/溯源矩阵|溯源矩阵]]

#### BL-20260622-01（v2 第二次描述）
- [[baselines/BL-20260622-01/README|基线索引]]
- [[baselines/BL-20260622-01/SRS-正式版|SRS 正式版]]
- [[baselines/BL-20260622-01/需求清单|需求清单]]
- [[baselines/BL-20260622-01/需求差异-BL01-BL02|需求差异报告]]
- [[baselines/BL-20260622-01/溯源矩阵|溯源矩阵（RTM）]]

### AI 智能体定义
- [[baselines/BL-20260622-01/agents/A1_库管_需求获取智能体|A1 库管 Agent]]
- [[baselines/BL-20260622-01/agents/A1_业务员_需求获取智能体|A1 业务员 Agent]]
- [[baselines/BL-20260622-01/agents/A1_采购_需求获取智能体|A1 采购 Agent]]
- [[baselines/BL-20260622-01/agents/A1_财务_需求获取智能体|A1 财务 Agent]]
- [[baselines/BL-20260622-01/agents/A1_老板_需求获取智能体|A1 老板 Agent]]
- [[baselines/BL-20260622-01/agents/A2_需求质量分析智能体|A2 需求质量分析 Agent]]

## 需求统计
| 指标 | 数值 |
|------|------|
| UR需求总数 | 53 |
| P0（必实现） | 27 |
| P1（重要） | 23 |
| P2（次要） | 3 |
| 涉众数 | 5 |
| v1 问答数 | 50轮 |
| v2 API获取 | 15段 |

## 规范文档
- [[../实践规范文档/SRS规范|SRS 规范]]
- [[../实践规范文档/需求溯源矩阵（RTM）规范|RTM 规范]]
- [[../实践规范文档/ADR架构决策记录生成规范（AI工程标准版）|ADR 规范]]
- [[../实践规范文档/架构风格声明生成规范（AI工程标准版）|ASD 规范]]
- [[../实践规范文档/模块划分与依赖拓扑生成规范（AI工程统一标准版）|MDS+DTS 规范]]
- [[../实践规范文档/三层约束设计生成规范（架构-模块-代码 AI工程标准版）|TLCD 规范]]
- [[../实践规范文档/OpenAPI YAML契约使用指南（配套OAS规范·AI工程闭环版）|OAS 规范]]
"""

w(os.path.join(BASE, 'wiki', '知识库首页.md'), home)
print("[OK] wiki/知识库首页.md (Obsidian home note)")

# ============================================================
# 5. Create .obsidian config
# ============================================================
obsidian = os.path.join(BASE, '.obsidian')
os.makedirs(obsidian, exist_ok=True)

app_config = {
    "newFileLocation": "folder",
    "newFileFolderPath": "wiki/summaries",
    "attachmentFolderPath": "wiki/attachments",
    "showLineNumber": True,
    "defaultViewMode": "source",
    "livePreview": True
}
w(os.path.join(obsidian, 'app.json'), json.dumps(app_config, indent=2, ensure_ascii=False))
print("[OK] .obsidian/app.json")

graph_config = {
    "search": "",
    "showTags": True,
    "collapse-filter": False,
    "colorGroups": [
        {"query": "path:raw", "color": {"a": 1, "rgb": 14719764}},
        {"query": "path:wiki/baselines", "color": {"a": 1, "rgb": 5263293}},
        {"query": "path:wiki/summaries", "color": {"a": 1, "rgb": 3401344}}
    ]
}
w(os.path.join(obsidian, 'graph.json'), json.dumps(graph_config, indent=2, ensure_ascii=False))
print("[OK] .obsidian/graph.json")

# ============================================================
# 6. Update BL1 README with Obsidian links
# ============================================================
bl1_new_readme = """# BL-20260605-01 基线

## 基线信息
| 属性 | 内容 |
|------|------|
| 基线版本 | BL-20260605-01（初始基线） |
| 项目名称 | 农资化肥经销管理系统（选题04） |
| 基线类型 | 初始需求基线（第一次描述·原始陈述） |
| 数据来源 | FirstRound/chat_loop_results(2).json |
| 创建日期 | 2026-06-05 |
| 对话阶段 | v1 第一次描述·原始陈述 |

## 基线产物

| 文件 | 说明 |
|------|------|
| [[README]] | 基线索引（本文件） |
| [[SRS-初稿]] | 软件需求规格说明书初稿 |
| [[需求记录汇总]] | 5涉众50轮完整对话 |
| [[需求清单]] | v1阶段提取的功能需求点 |
| [[溯源矩阵]] | v1初步需求溯源矩阵 |
| [[UML模型/]] | UML建模产物（占位） |

## 关联基线
- 下一基线：[[../BL-20260622-01/README|BL-20260622-01]]（v2 第二次描述）
- 需求差异：[[../BL-20260622-01/需求差异-BL01-BL02|v1->v2 差异报告]]

## 涉众需求概要
| 涉众 | 问答数 | 核心关注领域 |
|------|--------|-------------|
| 库管 | 10轮 | 出入库扫码、批次效期管理、FIFO、盘点、库位、破损处理 |
| 业务员 | 10轮 | 客户赊销、多级价格、移动下单、业绩统计、客户回访 |
| 采购 | 10轮 | 供应商资质、农时采购计划、分批入库、价格波动、成本分析 |
| 财务 | 10轮 | 应收欠款催收、多税率发票、批次成本核算、返利、补贴台账 |
| 老板 | 10轮 | 经营看板、库存资金占用、绩效排名、赊销管控、同比环比 |

## 对话原始数据
| 涉众 | v1文件 |
|------|--------|
| 库管 | [[../../raw/notes/库管-20260605-需求记录-v1]] |
| 业务员 | [[../../raw/notes/业务员-20260605-需求记录-v1]] |
| 采购 | [[../../raw/notes/采购-20260605-需求记录-v1]] |
| 财务 | [[../../raw/notes/财务-20260605-需求记录-v1]] |
| 老板 | [[../../raw/notes/老板-20260605-需求记录-v1]] |
"""

w(os.path.join(BL1, 'README.md'), bl1_new_readme)
print("[OK] BL-20260605-01/README.md (updated)")

# ============================================================
# Summary
# ============================================================
print("\n" + "=" * 60)
print("KNOWLEDGE BASE BUILD COMPLETE")
print("=" * 60)
print(f"""
Karpathy 四层架构:
  Layer 1 (raw/notes/):         10 dialogue files
  Layer 2 (wiki/summaries/):     UML models (pending A3)
  Layer 3 (wiki/baselines/):     2 baselines, {TOTAL} UR requirements
  Layer 4 (compile.js):          Validation + index generation

Obsidian 配置:
  .obsidian/app.json             Editor config
  .obsidian/graph.json           Graph view color groups

入口文件: wiki/知识库首页.md
编译验证: node compile.js
""")
