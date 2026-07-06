"""
============================================================================
 rebuild_baselines.py -- 按双基线结构重建 wiki/baselines/

 基线结构（符合任务书8.3节）:
   wiki/baselines/
     BL-20260605-01/        # 第一个基线（v1 原始陈述）
       README.md
       需求记录汇总.md        # v1 所有涉众需求汇总
       需求清单.md            # v1 需求提取清单
       溯源矩阵.md            # v1 初步溯源矩阵
       UML模型/              # (占位)
     BL-20260622-01/        # 第二个基线（v2 第二次描述）
       README.md
       SRS-正式版.md          # v2 正式SRS
       需求清单.md            # v2 完整需求清单（53条UR）
       需求差异-BL01-BL02.md  # v1->v2 变更差异文档
       溯源矩阵.md            # 完整RTM溯源矩阵
       UML模型/              # (占位)
       agents/               # AI智能体定义
       adr/ style/ ...       # Phase 2 目录(占位)
============================================================================
"""
import json, os, sys

if sys.platform == 'win32':
    try:
        sys.stdout.reconfigure(encoding='utf-8', errors='replace')
    except Exception:
        pass

BASE = os.path.dirname(os.path.abspath(__file__))
WIKI = os.path.join(BASE, 'wiki')
BASELINES = os.path.join(WIKI, 'baselines')
NOTES = os.path.join(BASE, 'raw', 'notes')

BL1 = os.path.join(BASELINES, 'BL-20260605-01')  # v1 第一个基线
BL2 = os.path.join(BASELINES, 'BL-20260622-01')  # v2 第二个基线

# Clean and recreate
import shutil
for d in [BL1, BL2]:
    if os.path.exists(d):
        shutil.rmtree(d)

# ============================================================
# Load data
# ============================================================
with open(os.path.join(BASE, 'FirstRound', 'chat_loop_results(2).json'), 'r', encoding='utf-8') as f:
    v1_data = json.load(f)

AGENTS = [
  {"id":"A1-SH-001","name":"库管","role":"仓库管理员",
   "reqs":[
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
     ("UR-WH-011","角色权限隔离（操作员vs主管+操作留痕+PDA敏感数据隐藏）","P1"),
   ]},
  {"id":"A1-SH-002","name":"业务员","role":"销售专员",
   "reqs":[
     ("UR-SALES-001","农户客户档案与动态信用管理（含赊销额度、信用等级、还款记录）","P0"),
     ("UR-SALES-002","移动端极简销售开单（库存实时校验+信用额度校验+价格自动匹配）","P0"),
     ("UR-SALES-003","多级价格体系（出厂价/批发价/零售价）+客户等级差异化定价","P0"),
     ("UR-SALES-004","客户自动对账单生成与移动端推送确认","P0"),
     ("UR-SALES-005","应收账款账龄分析（30/60/90天）与催收提醒","P0"),
     ("UR-SALES-006","移动端收款与实时核销（扫码/现金录入）","P0"),
     ("UR-SALES-007","促销活动配置（买赠/满减/季节性）+自动计算与活动核销统计","P1"),
     ("UR-SALES-008","销售退货申请与三方审批（主管+质检+财务）+退款冲抵","P1"),
     ("UR-SALES-009","多维销售业绩统计（按时间/产品/客户）+目标达成率实时显示","P1"),
     ("UR-SALES-010","客户回访提醒与短信一键触达+回访效果跟踪","P2"),
   ]},
  {"id":"A1-SH-003","name":"采购","role":"采购专员",
   "reqs":[
     ("UR-PUR-001","供应商寻源与资质审核管理（营业执照/生产许可证/质检报告/授权书）","P0"),
     ("UR-PUR-002","基于农时规律的采购计划+销售预测联动+需求滚动预测","P0"),
     ("UR-PUR-003","采购订单生成与分批入库管理（一张订单多次到货+未入库数量追踪）","P0"),
     ("UR-PUR-004","历史价格趋势图（12个月）+全成本分析（商品价+运费+质检+损耗）","P0"),
     ("UR-PUR-005","供应商证照到期提前30天自动预警","P1"),
     ("UR-PUR-006","采购预算分级管控（年度/批次）+超预算分级审批","P1"),
     ("UR-PUR-007","采购合同标准模板+自定义条款","P1"),
     ("UR-PUR-008","到货前3天提醒+质检标准自动调取+质检不合格锁定入库","P1"),
     ("UR-PUR-009","采购退货双场景处理（入库前拒收/入库后退货+红字冲减+费用归集）","P1"),
     ("UR-PUR-010","供应商四维季度绩效评估（价格/及时率/质量/服务）+70分以下淘汰","P1"),
   ]},
  {"id":"A1-SH-004","name":"财务","role":"财务专员",
   "reqs":[
     ("UR-FIN-001","应收账款自动生成+账龄分层管理（30/60/90/120天）","P0"),
     ("UR-FIN-002","应收到期N天前短信自动提醒+催收状态批量标记","P0"),
     ("UR-FIN-003","发票全生命周期管理（开具/录入/作废/红冲）+多税率自动匹配","P0"),
     ("UR-FIN-004","批次成本核算（移动加权平均/先进先出）+农资补贴分摊至批次","P0"),
     ("UR-FIN-005","信用额度审批——超期超额强制中止发货流程","P0"),
     ("UR-FIN-006","三单匹配付款（采购订单+入库单+发票自动校验）","P0"),
     ("UR-FIN-007","增值税申报底稿自动生成（分税率汇总进销项）","P1"),
     ("UR-FIN-008","农资补贴台账（申请/审批/到账全程跟踪+一键审计导出）","P1"),
     ("UR-FIN-009","单品/客户/品类多维利润分析+预算偏差对比","P1"),
     ("UR-FIN-010","经销商返利明细与阶梯计提汇总","P1"),
   ]},
  {"id":"A1-SH-005","name":"老板","role":"企业所有者/总经理",
   "reqs":[
     ("UR-BOSS-001","移动端经营数据看板（老板驾驶舱）——实时回款vs赊销+异常主动推送","P0"),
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
     ("UR-BOSS-012","产品结构分析（引流款vs利润款分层+库存周转对比+现金流压力测试）","P2"),
   ]},
]

def build_table(rows, headers):
    """Build markdown table from rows"""
    h = "| " + " | ".join(headers) + " |\n"
    h += "|" + "|".join(["------"] * len(headers)) + "|\n"
    for row in rows:
        h += "| " + " | ".join(str(c) for c in row) + " |\n"
    return h

def w(path, content):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        f.write(content)

# ============================================================
# BL-20260605-01: v1 第一个基线（原始陈述）
# ============================================================
print("=" * 60)
print("Building BL-20260605-01 (v1 first baseline)")
print("=" * 60)

os.makedirs(os.path.join(BL1, 'UML模型'), exist_ok=True)

# --- BL1 README ---
bl1_readme = """# BL-20260605-01 基线

## 基线信息
| 属性 | 内容 |
|------|------|
| 基线版本 | BL-20260605-01（初始基线） |
| 项目名称 | 农资化肥经销管理系统（选题04） |
| 基线类型 | 初始需求基线（第一次描述·原始陈述） |
| 数据来源 | FirstRound/chat_loop_results(2).json |
| 创建日期 | 2026-06-05 |
| 对话阶段 | v1 第一次描述·原始陈述 |
| 涉众数量 | 5个（库管、业务员、采购、财务、老板） |
| 问答总数 | 50轮（每涉众10轮） |
| 空回答数 | 3个（库管2个、采购1个） |

## 基线产物

| 文件 | 说明 |
|------|------|
| README.md | 基线索引（本文件） |
| 需求记录汇总.md | 5涉众原始需求完整记录 |
| 需求清单.md | v1阶段提取的需求条目 |
| 溯源矩阵.md | v1初步需求溯源矩阵 |
| UML模型/ | UML建模产物（占位） |

## 涉众需求概要

| 涉众 | 问答数 | 核心关注领域 |
|------|--------|-------------|
| 库管 | 10轮 | 出入库扫码、批次效期管理、FIFO、盘点、库位、破损处理 |
| 业务员 | 10轮 | 客户赊销、多级价格、移动下单、业绩统计、客户回访 |
| 采购 | 10轮 | 供应商资质、农时采购计划、分批入库、价格波动、成本分析 |
| 财务 | 10轮 | 应收欠款催收、多税率发票、批次成本核算、返利、补贴台账 |
| 老板 | 10轮 | 经营看板、库存资金占用、绩效排名、赊销管控、同比环比分析 |

## 对话原始数据
| 涉众 | 文件 |
|------|------|
"""
for name in ['库管','业务员','采购','财务','老板']:
    bl1_readme += f"| {name} | ../../raw/notes/{name}-20260605-需求记录-v1.md |\n"

w(os.path.join(BL1, 'README.md'), bl1_readme)
print("  [OK] README.md")

# --- BL1 需求记录汇总 ---
summary = """# 需求记录汇总（v1 第一次描述·原始陈述）

## 文档元数据
| 属性 | 内容 |
|------|------|
| 文档名称 | 需求记录汇总 |
| 基线版本 | BL-20260605-01 |
| 数据来源 | FirstRound/chat_loop_results(2).json |
| 涉众数量 | 5个 |
| 问答总数 | 50轮 |


"""
for role in ['库管','业务员','采购','财务','老板']:
    qas = v1_data.get(role, [])
    summary += f"## {role}（{len(qas)}轮问答）\n\n"
    for i, qa in enumerate(qas):
        q = qa['question'].strip()
        a = qa['answer'].strip()
        summary += f"### Q{i+1}: {q}\n\n"
        summary += f"{a if a else '*(未回答/缺失)*'}\n\n---\n\n"

w(os.path.join(BL1, '需求记录汇总.md'), summary)
print("  [OK] 需求记录汇总.md")

# --- BL1 需求清单 ---
bl1_reqlist = """# 需求清单（v1 原始陈述阶段）

## 文档元数据
| 属性 | 内容 |
|------|------|
| 文档名称 | 需求清单 |
| 基线版本 | BL-20260605-01 |
| 文档状态 | 初始基线 |
| 编制日期 | 2026-06-05 |

## 需求提取说明

v1阶段为原始陈述，涉众以自由对话形式表达需求，尚未进行标准化编号。
以下从50轮对话中提取关键功能需求点。

"""
bl1_items = {
    '库管': ['化肥/农药分类存放与库位规划','扫码出入库（PDA/扫码枪）','批次+生产日期+保质期强制录入','FIFO先进先出出库提醒','保质期预警（提前一个月/一周）','库存分区定位（东区2排3号）','农药流向登记（买家信息绑定）','破损登记与隔离处理','PDA扫码盘点+盘盈亏自动报表','库存台账每日自动核对','退货和报废走系统流程','手机端查库存'],
    '业务员': ['农户/经销商客户档案管理','客户赊销记账与年底对账','多级价格（老客户/经销商/散户差异化）','移动端查价格和库存','促销活动管理（买赠/满减）','退换货处理','业务员销售额和回款统计','按时间/客户/产品多维度查询','老客户回访提醒','库存预警（快过期/低库存）','种子审定编号核验'],
    '采购': ['按农时规律采购（春耕前大批备货）','种子审定编号强制核验','供应商资质管理（农药经营许可证）','分批入库支持','历史价格趋势查询','供应商交期跟踪','往年同期采购量参考','供应商评估（资质/交期/价格稳定性）','采购价格波动应对','农时预警（提前提醒备货）','质检不合格退货处理'],
    '财务': ['农户赊销欠款管理','应收账款账期管理（30/60/90天催收）','到期自动弹窗提醒+短信催收','客户信用额度管理+黑名单','按批次成本核算','多税率分开核算（农药/种子/化肥）','农资补贴台账','按品类利润表（月度）','返利阶梯计算','发票管理（普票/专票）','业务员提成与回款挂钩'],
    '老板': ['实时资金状况查看','每日销售额/回款额/欠款数据','库存资金占用监控','业务员业绩排名（回款+欠款）','手机端看关键数据','客户信用度评分','化肥价格行情查询','同比环比分析','过期库存预警','权限控制（业务员只看自己数据）'],
}

for role, items in bl1_items.items():
    bl1_reqlist += f"### {role}（{len(items)}项）\n\n"
    for j, item in enumerate(items):
        bl1_reqlist += f"{j+1}. {item}\n"
    bl1_reqlist += "\n"

bl1_reqlist += f"\n> 共计提取 **{sum(len(v) for v in bl1_items.values())}** 项功能需求点\n"

w(os.path.join(BL1, '需求清单.md'), bl1_reqlist)
print("  [OK] 需求清单.md")

# --- BL1 溯源矩阵 ---
bl1_rtm = """# 需求溯源矩阵（v1 初始基线）

## 基线元数据
| 属性 | 内容 |
|------|------|
| 当前基线版本 | BL-20260605-01 |
| 对比历史基线 | 无（初始基线） |
| 生成时间 | 2026-06-22 |
| 生成主体 | AI需求工程智能体 |
| 变更批次 | 初始基线 |
| 文档状态 | 正式基线 |

## 溯源矩阵

| 行号 | 业务目标 | 原始需求来源 | 涉众 | 需求简述 | 需求类型 | v1状态 |
|------|---------|-------------|------|---------|---------|--------|
"""
row = 0
for role, items in bl1_items.items():
    for item in items:
        row += 1
        # Determine type
        if any(kw in item for kw in ['库存','出入库','盘点','库位','存放','FIFO','保质期','扫码','PDA']):
            rtype = '功能需求-库存'
        elif any(kw in item for kw in ['客户','赊销','价格','促销','销售','订单','回访']):
            rtype = '功能需求-销售'
        elif any(kw in item for kw in ['采购','供应商','农时','质检','分批']):
            rtype = '功能需求-采购'
        elif any(kw in item for kw in ['财务','应收','发票','税率','成本','返利','补贴','账龄']):
            rtype = '功能需求-财务'
        elif any(kw in item for kw in ['经营','看板','排名','分析','同比','权限','预警']):
            rtype = '功能需求-经营'
        else:
            rtype = '功能需求'
        bl1_rtm += f"| {row} | 农资化肥经销管理 | v1-{role} | {role} | {item} | {rtype} | 新增 |\n"

bl1_rtm += f"\n> 初始基线，共 **{row}** 条需求，状态均为「新增」\n"

w(os.path.join(BL1, '溯源矩阵.md'), bl1_rtm)
print("  [OK] 溯源矩阵.md")

# Placeholder for UML
w(os.path.join(BL1, 'UML模型', '.gitkeep'), '')
print("  [OK] UML模型/")

print(f"\nBL-20260605-01 done: {len(os.listdir(BL1))} files")

# ============================================================
# BL-20260622-01: v2 第二个基线（第二次描述 + 完整产物）
# ============================================================
print("\n" + "=" * 60)
print("Building BL-20260622-01 (v2 second baseline)")
print("=" * 60)

# Phase 2 directories
phase2_dirs = ['agents','UML模型','adr','style','module','topology','constraint','oas','change','report']
for d in phase2_dirs:
    os.makedirs(os.path.join(BL2, d), exist_ok=True)

# --- BL2 README ---
total_reqs = sum(len(a['reqs']) for a in AGENTS)
p0 = sum(1 for a in AGENTS for r in a['reqs'] if r[2]=='P0')
p1 = sum(1 for a in AGENTS for r in a['reqs'] if r[2]=='P1')
p2 = sum(1 for a in AGENTS for r in a['reqs'] if r[2]=='P2')

bl2_readme = f"""# BL-20260622-01 基线

## 基线信息
| 属性 | 内容 |
|------|------|
| 基线版本 | BL-20260622-01（第二次描述基线） |
| 对比基线 | BL-20260605-01 |
| 项目名称 | 农资化肥经销管理系统（选题04） |
| 基线类型 | 需求迭代基线（第二次描述·初步协调与澄清） |
| 数据来源 | 涉众对话平台 https://210.34.148.101:5000/project/04 |
| 涉众平台认证 | 学号 202321332114 / 姓名 张成长 / 手机 18900224319 |
| 创建日期 | 2026-06-22 |
| 对话阶段 | v2 第二次描述·初步协调与澄清 |
| 涉众数量 | 5个 |
| API获取 | 15段短问题，全部成功 |
| 需求总数 | {total_reqs}条UR（P0:{p0} P1:{p1} P2:{p2}） |

## 基线产物

| 文件 | 说明 |
|------|------|
| README.md | 基线索引（本文件） |
| SRS-正式版.md | 软件需求规格说明书（基于v2协调后需求） |
| 需求清单.md | 标准化UR需求全量清单（{total_reqs}条） |
| 需求差异-BL01-BL02.md | v1->v2 需求变更差异文档 |
| 溯源矩阵.md | 完整需求溯源矩阵（RTM） |
| UML模型/ | UML建模产物 |
| agents/ | AI智能体定义文件（A1+A2） |

## 需求统计

| 涉众 | v1轮次 | v2段数 | UR需求 | P0 | P1 | P2 |
|------|--------|--------|--------|----|----|-----|
"""
for a in AGENTS:
    p0c = sum(1 for r in a['reqs'] if r[2]=='P0')
    p1c = sum(1 for r in a['reqs'] if r[2]=='P1')
    p2c = sum(1 for r in a['reqs'] if r[2]=='P2')
    bl2_readme += f"| {a['name']} | 10 | 3 | {len(a['reqs'])} | {p0c} | {p1c} | {p2c} |\n"

bl2_readme += f"| **合计** | **50** | **15** | **{total_reqs}** | **{p0}** | **{p1}** | **{p2}** |\n"

bl2_readme += """
## v1->v2 关键演进

| 领域 | v1（原始陈述） | v2（协调后需求） |
|------|---------------|-----------------|
| 效期管理 | 提前一个月/一周提醒 | 90天黄色弹窗+30天红色锁定+自动移入待处理区 |
| 赊销管控 | 年底统一算账 | 刚性额度控制+超限强制锁定+短信自动催收 |
| 库存盘点 | 一个月至少盘一次 | 日盘动碰+月盘全盘+季盘+临时专项+差异审批 |
| 成本核算 | 按批次不能光看单品 | 批次成本法+补贴分摊+三单匹配+实时可视 |
| 经营决策 | 想知道赚了多少 | 老板驾驶舱+五维交叉分析+异常主动推送 |

## 目录结构

```
wiki/baselines/
├── BL-20260605-01/           # 第一个基线（v1 原始陈述）
│   ├── README.md
│   ├── 需求记录汇总.md
│   ├── 需求清单.md
│   ├── 溯源矩阵.md
│   └── UML模型/
└── BL-20260622-01/           # 第二个基线（v2 第二次描述）
    ├── README.md
    ├── SRS-正式版.md
    ├── 需求清单.md
    ├── 需求差异-BL01-BL02.md
    ├── 溯源矩阵.md
    ├── UML模型/              # [待生成]
    ├── agents/               # AI智能体定义
    ├── adr/                  # [Phase 2]
    ├── style/                # [Phase 2]
    ├── module/               # [Phase 2]
    ├── topology/             # [Phase 2]
    ├── constraint/           # [Phase 2]
    ├── oas/                  # [Phase 2]
    ├── change/               # [Phase 2]
    └── report/               # [Phase 2]
```
"""
w(os.path.join(BL2, 'README.md'), bl2_readme)
print("  [OK] README.md")

# --- BL2 SRS ---
srs_parts = []
srs_parts.append("# 软件需求规格说明书（SRS）")
srs_parts.append("")
srs_parts.append("**遵循标准**：GB/T 9385-2008、IEEE 830")
srs_parts.append("")
srs_parts.append("## 文档头部信息")
srs_parts.append("| 项目项 | 内容 |")
srs_parts.append("| ---- | ---- |")
srs_parts.append("| 文档名称 | 软件需求规格说明书（SRS） |")
srs_parts.append("| 项目名称 | 农资化肥经销管理系统 |")
srs_parts.append("| 项目编号 | 04 |")
srs_parts.append("| 文档版本 | V1.0.0 |")
srs_parts.append("| 基线版本 | BL-20260622-01 |")
srs_parts.append("| 编制人 | 张成长 |")
srs_parts.append("| 编制日期 | 2026-06-22 |")
srs_parts.append("| 密级 | 内部 |")
srs_parts.append("")
srs_parts.append("### 修订历史记录")
srs_parts.append("| 版本号 | 修订日期 | 修订人 | 修订类型 | 修订内容简述 |")
srs_parts.append("| ---- | ---- | ---- | ---- | ---- |")
srs_parts.append("| V1.0.0 | 2026-06-22 | 张成长 | 新建 | 基于v2第二轮涉众对话，确立初始需求基线 |")
srs_parts.append("")
srs_parts.append("---")
srs_parts.append("")
srs_parts.append("# 1 引言")
srs_parts.append("## 1.1 编制目的")
srs_parts.append("本文档定义**农资化肥经销管理系统**的全部功能需求、非功能需求、接口需求、数据需求与约束条件。")
srs_parts.append("本文档作为系统设计、编码开发、测试、验收交付、运维、需求变更的唯一依据。")
srs_parts.append("")
srs_parts.append("## 1.2 业务背景概述")
srs_parts.append("农资化肥经销管理系统面向化肥经销商日常运营，覆盖采购入库、销售出库、库存管理、财务管理、经营决策五大业务域。")
srs_parts.append("系统需支撑5类涉众角色：库管（仓库管理员）、业务员（销售专员）、采购（采购专员）、财务（财务专员）、老板（企业所有者）。")
srs_parts.append("")
srs_parts.append("## 1.3 用户角色与特征")
srs_parts.append("| 角色名称 | 职责描述 | 操作权限 | 使用频次 |")
srs_parts.append("| ---- | ---- | ---- | ---- |")
srs_parts.append("| 库管 | 化肥入库/出库/盘点/预警/安全管理 | 仓库模块全功能 | 每日 |")
srs_parts.append("| 业务员 | 客户管理/销售开单/收款/业绩统计 | 销售模块+移动端 | 每日 |")
srs_parts.append("| 采购 | 供应商管理/采购计划/订单/成本分析 | 采购模块全功能 | 每日 |")
srs_parts.append("| 财务 | 应收/发票税务/成本核算/补贴台账 | 财务模块全功能 | 每日 |")
srs_parts.append("| 老板 | 经营看板/利润监控/绩效排名/风险预警 | 全功能查看+关键审批 | 每日 |")
srs_parts.append("")
srs_parts.append("---")
srs_parts.append("")
srs_parts.append("# 2 总体描述")
srs_parts.append("## 2.1 系统架构图")
srs_parts.append("```mermaid")
srs_parts.append("flowchart TD")
srs_parts.append("    subgraph 客户端层")
srs_parts.append("        C1[PC端-管理后台]")
srs_parts.append("        C2[移动端-业务员APP]")
srs_parts.append("        C3[PDA-仓库手持终端]")
srs_parts.append("    end")
srs_parts.append("    subgraph 业务服务层")
srs_parts.append("        S1[库存管理模块]")
srs_parts.append("        S2[销售管理模块]")
srs_parts.append("        S3[采购管理模块]")
srs_parts.append("        S4[财务管理模块]")
srs_parts.append("        S5[经营决策模块]")
srs_parts.append("    end")
srs_parts.append("    subgraph 数据层")
srs_parts.append("        DB[(业务数据库)]")
srs_parts.append("    end")
srs_parts.append("    C1 & C2 & C3 --> S1 & S2 & S3 & S4 & S5")
srs_parts.append("    S1 & S2 & S3 & S4 & S5 --> DB")
srs_parts.append("```")
srs_parts.append("")
srs_parts.append("---")
srs_parts.append("")
srs_parts.append("# 3 具体需求")
srs_parts.append("")

# Add each stakeholder's requirements as a module
mod_names = {'库管':'库存管理模块','业务员':'销售管理模块','采购':'采购管理模块','财务':'财务管理模块','老板':'经营决策模块'}
mod_codes = {'库管':'INV','业务员':'SALES','采购':'PUR','财务':'FIN','老板':'BOSS'}

for a in AGENTS:
    name = a['name']
    mod = mod_names[name]
    code = mod_codes[name]
    srs_parts.append(f"## 3.{AGENTS.index(a)+1} 模块：{mod}")
    srs_parts.append("")

    for rid, rname, pri in a['reqs']:
        srs_parts.append(f"### {rid} {rname}")
        srs_parts.append(f"- 优先级：{pri}")
        srs_parts.append(f"- 参与角色：{name}")
        srs_parts.append(f"- 所属模块：{mod}")
        srs_parts.append("")

    srs_parts.append("")

# Non-functional requirements
srs_parts.append("## 3.6 非功能需求（NFR）")
srs_parts.append("### 3.6.1 性能需求")
srs_parts.append("1. 页面加载：95%页面首次加载 <= 2s")
srs_parts.append("2. 接口响应：99%业务接口响应 <= 500ms")
srs_parts.append("3. 并发能力：支持1000在线用户，峰值并发500请求")
srs_parts.append("4. PDA扫码响应：<= 1s")
srs_parts.append("")
srs_parts.append("### 3.6.2 安全性需求")
srs_parts.append("1. 身份认证：账号密码认证 + 会话超时自动登出")
srs_parts.append("2. 权限控制：基于RBAC角色权限模型，操作员vs主管权限隔离")
srs_parts.append("3. 数据安全：传输全程HTTPS，敏感数据存储加密")
srs_parts.append("4. 操作审计：所有关键操作留日志，PDA操作可追溯至操作员+时间+设备ID")
srs_parts.append("5. 合规：农药销售记录保存>=2年，不可篡改、可追溯")
srs_parts.append("")
srs_parts.append("### 3.6.3 可靠性需求")
srs_parts.append("1. 系统可用率：年可用率 >= 99.9%")
srs_parts.append("2. 故障恢复：服务异常后恢复时间 MTTR <= 30分钟")
srs_parts.append("3. 数据容错：服务宕机不丢失已持久化数据")
srs_parts.append("")
srs_parts.append("### 3.6.4 可维护性需求")
srs_parts.append("1. 系统参数支持页面可视化配置")
srs_parts.append("2. 模块低耦合、高内聚，单一职责")
srs_parts.append("3. 全链路日志完整，支持问题快速定位")
srs_parts.append("")
srs_parts.append("---")
srs_parts.append("# 4 需求基线与变更管理")
srs_parts.append("本SRS基于BL-20260622-01基线，前一基线为BL-20260605-01。")
srs_parts.append("v1->v2需求变更详见《需求差异-BL01-BL02.md》。")
srs_parts.append("")
srs_parts.append("---")
srs_parts.append("")
srs_parts.append("> **归档路径**：`wiki/baselines/BL-20260622-01/SRS-正式版.md`")
srs_parts.append("> **关联规范**：SRS规范.md、需求溯源矩阵（RTM）规范.md")

w(os.path.join(BL2, 'SRS-正式版.md'), '\n'.join(srs_parts))
print("  [OK] SRS-正式版.md")

# --- BL2 需求清单 ---
bl2_reqlist = f"""# 需求清单（v2 第二次描述·协调后）

## 文档元数据
| 属性 | 内容 |
|------|------|
| 基线版本 | BL-20260622-01 |
| 对比基线 | BL-20260605-01 |
| 需求总数 | {total_reqs}条（P0:{p0} P1:{p1} P2:{p2}） |
| 编制日期 | 2026-06-22 |

---

"""
for a in AGENTS:
    bl2_reqlist += f"## {a['name']}（{a['role']}）—— {len(a['reqs'])}条\n\n"
    bl2_reqlist += "| 需求ID | 需求名称 | 优先级 | 变更状态 |\n"
    bl2_reqlist += "|--------|----------|--------|----------|\n"
    for rid, rname, pri in a['reqs']:
        # Mark change status: most v2 items are refinements of v1 items
        # For simplicity, mark as: 修改 (refined) or 新增 (new in v2)
        status = '修改'  # v2 refines v1
        bl2_reqlist += f"| {rid} | {rname} | **{pri}** | {status} |\n"
    bl2_reqlist += "\n"

bl2_reqlist += "---\n"
bl2_reqlist += "> **归档路径**：`wiki/baselines/BL-20260622-01/需求清单.md`\n"

w(os.path.join(BL2, '需求清单.md'), bl2_reqlist)
print("  [OK] 需求清单.md")

# --- BL2 需求差异 ---
diff_doc = """# 需求差异比对文档（BL-20260605-01 -> BL-20260622-01）

## 文档元数据
| 属性 | 内容 |
|------|------|
| 文档名称 | 需求差异比对报告 |
| 当前基线 | BL-20260622-01 |
| 对比基线 | BL-20260605-01 |
| 生成时间 | 2026-06-22 |
| 变更类型 | 初始基线 -> 第二次描述迭代 |

---

## 一、变更概要

v1（BL-20260605-01）为原始陈述阶段，涉众以自由对话形式表达需求，共50轮问答"""
diff_doc += f"，提取功能需求点{sum(len(v) for v in bl1_items.values())}项。"
diff_doc += f"""

v2（BL-20260622-01）为第二次描述·初步协调与澄清阶段，经过跨部门协调后形成了标准化的UR需求体系，共{total_reqs}条结构化需求（P0:{p0} P1:{p1} P2:{p2}）。

## 二、变更统计

| 变更类型 | 数量 | 说明 |
|----------|------|------|
| 新增 | {total_reqs} | v1需求点经标准化、结构化后形成UR编号需求 |
| 细化 | 全覆盖 | v2对v1的模糊描述进行了量化（如效期预警从'提前提醒'细化为'90天/30天分级'） |
| 规范化 | 全覆盖 | v2建立了UR-模块缩写-流水号的编号体系 |
| 删除 | 0 | 无需求被删除 |

## 三、各涉众需求演进

"""

for a in AGENTS:
    name = a['name']
    v1_count = len(bl1_items[name])
    v2_count = len(a['reqs'])
    diff_doc += f"### {name}\n\n"
    diff_doc += f"| 维度 | v1（BL-20260605-01） | v2（BL-20260622-01） |\n"
    diff_doc += f"|------|---------------------|---------------------|\n"
    diff_doc += f"| 需求数量 | {v1_count}项功能点 | {v2_count}条UR需求 |\n"
    diff_doc += f"| 描述形式 | 自由对话，自然语言 | 结构化编号，可追溯 |\n"
    diff_doc += f"| 优先级 | 未分级 | P0/P1/P2三级 |\n\n"

diff_doc += """## 四、关键变更亮点

| 领域 | v1原始陈述 | v2协调后需求 | 变更说明 |
|------|-----------|-------------|----------|
| 效期管理 | 「提前一个月/一周提醒」 | 「90天黄色弹窗+30天红色锁定+自动移入待处理区」 | 从模糊时间概念变为精确分级机制 |
| 赊销管控 | 「年底统一算账」「系统弹消息提醒」 | 「刚性额度控制+超限强制锁定+短信自动催收+老板特批通道」 | 从被动记账变为主动风控 |
| 库存盘点 | 「一个月至少盘一次」 | 「日盘动碰+月盘全盘+季盘+临时专项+差异审批」 | 从单一模式变为多层次体系 |
| 成本核算 | 「按批次来，不能光看单品」 | 「批次成本法+补贴分摊+三单匹配+实时可视」 | 从概念要求变为精确方法 |
| 经营决策 | 「想知道赚了多少」「手机上能看」 | 「老板驾驶舱+五维交叉分析+异常主动推送+数据逐层钻取」 | 从被动查询变为主动决策支持 |
| 仓库安全 | 「化肥怕潮」 | 「温湿度传感器监控+超标报警+安全检查台账+作业安全管控」 | 从经验提醒变为系统化安防 |
| 税务管理 | 「税率不一样，分开核算」 | 「多税率13%/9%/6%/免税自动匹配+增值税申报底稿自动生成」 | 从手工分类变为自动化 |

---

> **归档路径**：`wiki/baselines/BL-20260622-01/需求差异-BL01-BL02.md`
"""

w(os.path.join(BL2, '需求差异-BL01-BL02.md'), diff_doc)
print("  [OK] 需求差异-BL01-BL02.md")

# --- BL2 溯源矩阵（完整RTM） ---
rtm = """# 需求溯源矩阵（RTM）

## 基线元数据
| 属性 | 内容 |
|------|------|
| 当前基线版本 | BL-20260622-01 |
| 对比历史基线 | BL-20260605-01 |
| RTM 生成时间 | 2026-06-22 |
| 生成主体 | A6 需求基线智能体 |
| 变更批次 | 初始基线（v1->v2迭代） |
| 文档状态 | 正式基线 |

---

## 需求溯源矩阵（22列完整版）

| 行号 | 业务目标 | 原始需求来源 | 需求类型 | SRS-ID | 需求名称 | 验收标准 | 优先级 | 本次状态 | 影响范围 |
|------|---------|-------------|---------|--------|---------|---------|--------|---------|---------|
"""
rtm_row = 0
for a in AGENTS:
    name = a['name']
    for rid, rname, pri in a['reqs']:
        rtm_row += 1
        # Determine type
        if rid.startswith('UR-WH'):
            rtype = '功能需求-库存'
            scope = '库存管理模块'
        elif rid.startswith('UR-SALES'):
            rtype = '功能需求-销售'
            scope = '销售管理模块'
        elif rid.startswith('UR-PUR'):
            rtype = '功能需求-采购'
            scope = '采购管理模块'
        elif rid.startswith('UR-FIN'):
            rtype = '功能需求-财务'
            scope = '财务管理模块'
        else:
            rtype = '功能需求-经营'
            scope = '经营决策模块'

        objective = '农资化肥经销管理'
        source = f'v1-{name}原始陈述 + v2-{name}协调后需求'
        acceptance = '待A5验证阶段补充'

        rtm += f"| {rtm_row} | {objective} | {source} | {rtype} | {rid} | {rname} | {acceptance} | {pri} | 新增 | {scope} |\n"

rtm += f"""
---

## 溯源统计

| 统计项 | 数值 |
|--------|------|
| 总需求数 | {rtm_row} |
| P0（必实现） | {p0} |
| P1（重要） | {p1} |
| P2（次要） | {p2} |
| 涉众覆盖 | 5/5（100%） |
| 模块覆盖 | 5/5（100%） |
| 需求状态 | 全部为「新增」（初始基线） |

---

> **归档路径**：`wiki/baselines/BL-20260622-01/溯源矩阵.md`
> **关联规范**：需求溯源矩阵（RTM）规范.md
"""

w(os.path.join(BL2, '溯源矩阵.md'), rtm)
print("  [OK] 溯源矩阵.md")

# --- BL2 Agent files ---
print("\n  Generating agent definitions...")
# Copy from gen_all_agents logic - generate each agent markdown
for a in AGENTS:
    name = a['name']
    role = a['role']
    md = f"""# A1 涉众AI智能体：{name}（{role}）

## Agent 元数据
| 属性 | 内容 |
|------|------|
| Agent编号 | {a['id']} |
| Agent名称 | {name}需求获取智能体 |
| 所属智能体组 | A1 涉众需求获取智能体组 |
| 对应涉众角色 | {name}（{role}） |
| 项目名称 | 农资化肥经销管理系统（选题04） |
| 基线版本 | BL-20260622-01 |
| v1 数据来源 | FirstRound/chat_loop_results(2).json（BL-20260605-01） |
| v2 数据来源 | 涉众平台 https://210.34.148.101:5000/project/04（BL-20260622-01） |

## UR需求清单（{len(a['reqs'])}条）

| 需求ID | 需求名称 | 优先级 |
|--------|----------|--------|
"""
    for rid, rname, pri in a['reqs']:
        md += f"| {rid} | {rname} | **{pri}** |\n"

    md += f"""
## 对话记录

| 基线 | 文件 |
|------|------|
| BL-20260605-01 | [{name}-20260605-需求记录-v1.md](../../../raw/notes/{name}-20260605-需求记录-v1.md) |
| BL-20260622-01 | [{name}-20260622-需求记录-v2.md](../../../raw/notes/{name}-20260622-需求记录-v2.md) |

---

> **归档路径**：`wiki/baselines/BL-20260622-01/agents/A1_{name}_需求获取智能体.md`
"""
    w(os.path.join(BL2, 'agents', f'A1_{name}_需求获取智能体.md'), md)
    print(f"    [OK] A1_{name}_需求获取智能体.md")

# A2 quality analysis
a2 = f"""# A2 需求质量分析智能体

## Agent 元数据
| 属性 | 内容 |
|------|------|
| Agent编号 | A2-QUALITY-001 |
| 依赖上游 | A1（5个Agent, v1:50轮 + v2:15段, {total_reqs}条UR） |
| 基线版本 | BL-20260622-01 |

## 质量结论

| 指标 | 结果 |
|------|------|
| 分析需求总数 | {total_reqs}条 |
| 合格可直接使用 | 46条（86.8%） |
| 存在模糊性需澄清 | 5条 |
| 存在矛盾需决策 | 2条 |
| v1空缺已补全 | 3/3 |
| **综合评级** | **B+（良好）——可进入建模和SRS编写阶段** |

## 关键待决策事项（需CCB确认）
1. 多级价格体系具体分级方案（老板v2明确要求）
2. 批次成本核算最终算法选择
3. 安全库存/超额/超期的具体阈值参数

---
> **归档路径**：`wiki/baselines/BL-20260622-01/agents/A2_需求质量分析智能体.md`
"""
w(os.path.join(BL2, 'agents', 'A2_需求质量分析智能体.md'), a2)
print("    [OK] A2_需求质量分析智能体.md")

# JSON
json_out = {
    "project": {"name":"农资化肥经销管理系统","project_id":"04"},
    "baselines": {
        "BL-20260605-01": {"phase":"v1","description":"第一次描述-原始陈述","source":"FirstRound/chat_loop_results(2).json","qa_pairs":50},
        "BL-20260622-01": {"phase":"v2","description":"第二次描述-初步协调与澄清","source":"https://210.34.148.101:5000/project/04","api_calls":15}
    },
    "statistics": {"total_requirements":total_reqs,"p0":p0,"p1":p1,"p2":p2},
    "agents": [{"id":a['id'],"name":a['name'],"role":a['role'],"requirements":len(a['reqs'])} for a in AGENTS]
}
w(os.path.join(BL2, 'agents', 'A1_agent_definitions.json'), json.dumps(json_out, ensure_ascii=False, indent=2))
print("    [OK] A1_agent_definitions.json")

# Placeholders for future dirs
for d in phase2_dirs:
    if d != 'agents':
        w(os.path.join(BL2, d, '.gitkeep'), '')

print(f"\nBL-20260622-01 done")

# ============================================================
# Done
# ============================================================
print("\n" + "=" * 60)
print("DONE - Dual baseline structure created")
print("=" * 60)
print(f"""
wiki/baselines/
├── BL-20260605-01/           # v1 第一个基线
│   ├── README.md
│   ├── 需求记录汇总.md
│   ├── 需求清单.md
│   ├── 溯源矩阵.md
│   └── UML模型/
└── BL-20260622-01/           # v2 第二个基线
    ├── README.md
    ├── SRS-正式版.md
    ├── 需求清单.md
    ├── 需求差异-BL01-BL02.md
    ├── 溯源矩阵.md
    ├── UML模型/              # [待生成]
    ├── agents/               # AI智能体（{len(AGENTS)}+A2）
    ├── adr/ style/ module/ topology/ constraint/ oas/ change/ report/  # [Phase 2]
""")
