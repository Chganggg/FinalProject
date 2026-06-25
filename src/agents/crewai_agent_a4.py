"""
 CrewAI Agent: A4 需求文档智能体（双版本版）
 v1需求 → SRS-初稿.md → BL-20260605-01/
 v2需求 → SRS-初稿.md → BL-20260622-01/
"""
import json, ssl, urllib.request, os, time, sys, re

DEEPSEEK_KEY = os.environ.get("DEEPSEEK_API_KEY", "")
PROJECT_ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
KB = os.path.join(PROJECT_ROOT, "knowledge_base")

ROLE = """你是一名资深软件需求规格说明书（SRS）撰写专家，15年以上的技术文档编写经验。
你精通IEEE 830、GB/T 9385-2008标准，能够将零散的需求对话转化为结构化、可追溯、可验证的SRS文档。
你擅长从涉众访谈记录和UML模型中提取功能需求、非功能需求、接口需求、数据需求，并按照标准模板组织。
你对农资化肥经销行业有深入理解，能准确描述入库/出库/盘点/采购/销售/财务/经营决策等业务域的详细需求。
你严格遵循SRS规范模板的结构：引言->总体描述->具体需求->需求基线管理->附录。"""

GOAL = """1. 分别基于v1和v2需求记录生成SRS初稿
2. 按照IEEE 830/GB/T 9385标准
3. 每个需求条目带唯一编号(FR-模块-流水号)、优先级、验收标准
4. v1→SRS-初稿.md→BL-20260605-01/  v2→SRS-初稿.md→BL-20260622-01/"""

BACKSTORY = """15年SRS编写经验。IEEE 830铁律：每个需求必须可验证。
农资SRS四个易遗漏点：农药记录>=2年合规、季节性赊销账期差异、FIFO效期校验分支、多税率发票匹配。"""

STAKEHOLDERS = ['库管', '业务员', '采购', '财务', '老板']

# 版本配置
VERSION_CONFIG = {
    "v1": {
        "label": "第一轮（原始陈述）",
        "date": "2026-06-05",
        "suffix": "-20260605-需求记录-v1",
        "baseline": "BL-20260605-01",
        "srs_name": "SRS-初稿.md",
        "doc_version": "V0.5.0",
        "doc_title": "软件需求规格说明书（SRS 初稿）",
    },
    "v2": {
        "label": "第二轮（第二次描述·初步协调与澄清）",
        "date": "2026-06-22",
        "suffix": "-20260622-需求记录-v2",
        "baseline": "BL-20260622-01",
        "srs_name": "SRS-初稿.md",
        "doc_version": "V1.0.0",
        "doc_title": "软件需求规格说明书（SRS 初稿）",
    },
}


def call_deepseek(prompt, max_tokens=8000):
    data = json.dumps({"model": "deepseek-v4-flash", "messages": [
        {"role": "system", "content": ROLE},
        {"role": "user", "content": prompt}
    ], "temperature": 0.3, "max_tokens": max_tokens}).encode("utf-8")
    req = urllib.request.Request("https://api.deepseek.com/v1/chat/completions",
        data=data, headers={"Content-Type": "application/json",
                            "Authorization": "Bearer " + DEEPSEEK_KEY}, method="POST")
    ctx = ssl.create_default_context()
    for a in range(1, 4):
        try:
            resp = urllib.request.urlopen(req, context=ctx, timeout=180)
            return json.loads(resp.read().decode("utf-8"))["choices"][0]["message"]["content"]
        except Exception as e:
            print(f"  retry {a}/3: {str(e)[:80]}")
            if a < 3: time.sleep(2)
    return None


def load_records(version, notes_dir=None):
    """加载指定版本的需求记录"""
    if notes_dir is None:
        notes_dir = os.path.join(KB, "raw", "notes")
    cfg = VERSION_CONFIG[version]
    records = {}
    for n in STAKEHOLDERS:
        fp = os.path.join(notes_dir, f"{n}{cfg['suffix']}.md")
        if os.path.exists(fp):
            with open(fp, 'r', encoding='utf-8') as f:
                records[n] = f.read()
    return records


def load_uml():
    """加载UML模型"""
    summaries_dir = os.path.join(KB, "wiki", "summaries")
    uml = ""
    if os.path.exists(summaries_dir):
        for fn in sorted(os.listdir(summaries_dir)):
            if fn.endswith('.puml'):
                fp = os.path.join(summaries_dir, fn)
                with open(fp, 'r', encoding='utf-8') as f:
                    uml += f"\n=== {fn} ===\n{f.read()[:2000]}\n"
    return uml


def extract_qa_summary(records):
    """提取全部需求摘要"""
    parts = []
    for n, c in records.items():
        qas = re.findall(r'###\s*Q\d+[:\s]\s*(.*?)(?=\n###|\n## |\Z)', c, re.DOTALL)
        qa_texts = [q.strip()[:300] for q in qas if len(q.strip()) > 20]
        parts.append(f"### {n}\n" + '\n'.join(f"- {qa}" for qa in qa_texts[:10]))
    return '\n\n'.join(parts)[:10000]


def generate_srs(version, records, uml):
    """为指定版本生成完整SRS"""
    cfg = VERSION_CONFIG[version]
    srs_parts = {}
    qa_summary = extract_qa_summary(records)

    # ===== Section 1-2: 引言 + 总体描述 =====
    print(f"  [2a] 第1-2章（引言+总体描述）...", end=' ', flush=True)
    s1 = call_deepseek(f"""请编写《农资化肥经销管理系统》SRS（{cfg['label']}）的以下章节：

【需求摘要】
{qa_summary[:8000]}

【请按以下模板编写】

# 1 引言
## 1.1 编制目的
## 1.2 文档范围（包含/排除）
## 1.3 术语、缩略语与定义
## 1.4 业务背景概述

# 2 总体描述
## 2.1 产品概述
## 2.2 系统架构图（用Mermaid flowchart TD绘制）
## 2.3 运行环境要求（硬件/软件/数据库/浏览器）
## 2.4 用户角色与特征（库管/业务员/采购/财务/老板）
## 2.5 设计与实现约束
## 2.6 假设与依赖""")
    print(f"{'OK' if s1 else 'FAIL'} ({len(s1) if s1 else 0})")
    srs_parts['1-2'] = s1

    # ===== Section 3: 逐模块功能需求 =====
    modules = [
        ("库存管理", "库管", "INV", ["入库管理","出库管理FIFO","库存盘点","效期预警","库位管理","安全管理","报表"]),
        ("销售管理", "业务员", "SALES", ["客户管理","销售开单","价格策略","促销活动","退货处理","对账收款","业绩统计","客户回访"]),
        ("采购管理", "采购", "PUR", ["供应商管理","采购计划","订单合同","入库跟踪","质检联动","退货处理","绩效评估","成本分析"]),
        ("财务管理", "财务", "FIN", ["应收管理","发票税务","批次成本","利润分析","补贴台账","财务报表","审批流程"]),
        ("经营决策", "老板", "BOSS", ["经营看板","利润监控","趋势分析","库存周转","客户分析","绩效排名","风险预警"]),
    ]

    for idx, (mod_name, stakeholder, mod_code, functions) in enumerate(modules):
        print(f"  [2b-{idx+1}] 3.{idx+1} {mod_name}...", end=' ', flush=True)
        content = records.get(stakeholder, "")[:8000]
        s3x = call_deepseek(f"""请为《农资化肥经销管理系统》SRS编写「{mod_name}模块」的需求规格。

【涉众需求记录（{stakeholder}）】
{content}

【UML模型参考】
{uml[:1500]}

【格式要求——每个功能一个FR条目】

### 3.{idx+1} 模块：{mod_name}

**FR-{mod_code}-001 功能名称**
- 优先级：P0/P1/P2
- 参与角色：{stakeholder}
- 前置条件：（描述）
- 触发方式：（描述）
- 业务流程：（1. 2. 3.）
- 业务规则：（量化规则）
- 后置状态：（描述）
- 验收标准：（可验证，含量化指标）

请至少生成{len(functions)}个FR条目，覆盖：{'、'.join(functions)}。""")
        print(f"{'OK' if s3x else 'FAIL'} ({len(s3x) if s3x else 0})")
        srs_parts[mod_name] = s3x

    # ===== Section 3.6: 非功能需求 + 接口需求 =====
    print(f"  [2c] 非功能需求+接口需求...", end=' ', flush=True)
    nfr = call_deepseek(f"""请为《农资化肥经销管理系统》SRS编写以下章节：

## 3.6 非功能需求（NFR）
### 3.6.1 性能需求（页面加载<=2s/接口<=500ms/1000在线用户/PDA扫码<=1s）
### 3.6.2 安全性需求（认证/RBAC权限/HTTPS/防注入/操作审计/农药记录>=2年）
### 3.6.3 可靠性需求（可用率>=99.9%/MTTR<=30min/数据容错）
### 3.6.4 可维护性需求（参数配置化/低耦合高内聚/全链路日志）
### 3.6.5 可扩展性需求（水平扩容/新模块不影响旧功能/接口向下兼容）
### 3.6.6 易用性需求（核心操作<=3步/错误提示清晰/界面统一）

## 3.7 外部接口需求（IFR）
### 3.7.1 涉众对话平台接口（https://210.34.148.101:5000/api/chat）
### 3.7.2 DeepSeek API接口（问题生成+质量分析）""")
    print(f"{'OK' if nfr else 'FAIL'} ({len(nfr) if nfr else 0})")
    srs_parts['NFR'] = nfr

    # ===== 组装完整SRS =====
    srs = f"""# {cfg['doc_title']}

**遵循标准**：GB/T 9385-2008、IEEE 830

## 文档头部信息
| 项目项 | 内容 |
| ---- | ---- |
| 文档名称 | {cfg['doc_title']} |
| 项目名称 | 农资化肥经销管理系统 |
| 项目编号 | 04 |
| 文档版本 | {cfg['doc_version']} |
| 基线版本 | {cfg['baseline']} |
| 版本阶段 | {cfg['label']} |
| 编制人 | A4需求文档智能体（DeepSeek deepseek-v4-flash） |
| 编制日期 | {cfg['date']} |
| 密级 | 内部 |

### 修订历史记录
| 版本号 | 修订日期 | 修订人 | 修订类型 | 修订内容简述 |
| ---- | ---- | ---- | ---- | ---- |
| {cfg['doc_version']} | {cfg['date']} | A4智能体 | 新建 | 基于{cfg['label']}需求，自动生成SRS |

---

"""
    if srs_parts.get('1-2'):
        srs += srs_parts['1-2'] + "\n\n---\n\n"

    srs += "# 3 具体需求\n\n"
    for mod_name, _, _, _ in modules:
        if srs_parts.get(mod_name):
            srs += srs_parts[mod_name] + "\n\n"

    if srs_parts.get('NFR'):
        srs += srs_parts['NFR'] + "\n\n"

    srs += f"""---

# 4 需求基线与变更管理
## 4.1 需求基线定义
本SRS基于{cfg['baseline']}基线。

## 4.2 需求变更流程
```mermaid
flowchart LR
    A[A1涉众AI沟通] --> B[A2需求质量分析]
    B --> C{{A2判断分支}}
    C -- 不通过 --> A
    C -- 通过 --> D[A3 UML建模]
    D --> E[A4 SRS生成]
```

---

## 附录A 引用文件
1. GB/T 9385-2008 计算机软件需求规格说明规范
2. IEEE 830 软件需求规格说明书标准
3. 涉众对话平台 https://210.34.148.101:5000/

## 附录B Agent生成链
| Agent | 输出 | 路径 |
|-------|------|------|
| A1(5个) | 需求记录 | raw/notes/*-{cfg['suffix']}.md |
| A2 | 质量分析报告 | docs/agents/A2_需求质量分析报告.md |
| A3 | UML模型 | wiki/summaries/ |
| A4 | SRS | wiki/baselines/{cfg['baseline']}/{cfg['srs_name']} |

---

> **生成者**: A4 需求文档智能体
> **归档路径**: `wiki/baselines/{cfg['baseline']}/{cfg['srs_name']}`
"""
    return srs


def run(version="v2"):
    """生成指定版本的SRS"""
    cfg = VERSION_CONFIG[version]
    output_dir = os.path.join(KB, "wiki", "baselines", cfg['baseline'])
    os.makedirs(output_dir, exist_ok=True)

    print("=" * 60)
    print(f"  A4 SRS生成 ({version} - {cfg['label']})")
    print(f"  输出: {output_dir}/{cfg['srs_name']}")
    print("=" * 60)

    print(f"\n[Step 1] 加载{version}需求记录 + UML模型...")
    records = load_records(version)
    uml = load_uml()
    print(f"  记录: {len(records)} 涉众")
    print(f"  UML: {len(uml)} chars")

    if len(records) < 3:
        print("  [ERROR] 需求记录不足3个涉众")
        return None

    print(f"\n[Step 2] 生成SRS各章节...")
    srs = generate_srs(version, records, uml)

    print(f"\n[Step 3] 保存...")
    srs_path = os.path.join(output_dir, cfg['srs_name'])
    with open(srs_path, 'w', encoding='utf-8') as f:
        f.write(srs)
    print(f"  {srs_path} ({len(srs)} chars)")

    print(f"\n{'='*60}")
    print(f"  A4完成: {cfg['srs_name']} -> {cfg['baseline']}/")
    print(f"{'='*60}")
    return srs


def run_both():
    """同时生成v1初稿和v2初稿"""
    print("\n" + "#" * 60)
    print("#  A4 双版本SRS生成")
    print("#" * 60)

    print("\n========== 第一部分: v1 SRS初稿 ==========")
    run("v1")

    print("\n========== 第二部分: v2 SRS初稿 ==========")
    run("v2")

    print("\n" + "#" * 60)
    print("#  全部完成")
    print("#  BL-20260605-01/SRS-初稿.md")
    print("#  BL-20260622-01/SRS-初稿.md")
    print("#" * 60)


if __name__ == "__main__":
    if sys.platform == "win32":
        try:
            sys.stdout.reconfigure(encoding="utf-8", errors="replace")
        except:
            pass

    if len(sys.argv) > 1 and sys.argv[1] == "--both":
        run_both()
    elif len(sys.argv) > 1 and sys.argv[1] in VERSION_CONFIG:
        run(sys.argv[1])
    else:
        print("用法:")
        print("  python crewai_agent_a4.py --both    # 同时生成v1初稿+v2初稿")
        print("  python crewai_agent_a4.py v1        # 仅生成v1 SRS初稿")
        print("  python crewai_agent_a4.py v2        # 仅生成v2 SRS初稿")
