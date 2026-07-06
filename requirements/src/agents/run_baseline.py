"""
 run_baseline.py -- 参数化基线运行脚本
 针对指定基线版本运行 A2-A6 全流程，并生成与上一基线的需求差异

 用法:
   python src/run_baseline.py BL-20260605-01   # 跑 v1 基线
   python src/run_baseline.py BL-20260622-01   # 跑 v2 基线（含 v1->v2 差异）
"""
import json, ssl, urllib.request, os, sys, re, time

# 编码修复
if sys.platform == "win32":
    try: sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    except: pass

PROJECT_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
KB_ROOT = os.path.join(PROJECT_ROOT, "knowledge_base")
sys.path.insert(0, PROJECT_ROOT)

from src.agents.crewai_agent_a3 import encode_plantuml, render_svg, clean_plantuml

DEEPSEEK_KEY = os.environ.get("DEEPSEEK_API_KEY", "")

# ============================================================
# 基线配置
# ============================================================
BASELINES = {
    "BL-20260605-01": {
        "version": "v1",
        "label": "第一轮（原始陈述）",
        "notes_suffix": "-20260605-需求记录-v1",
        "date": "2026-06-05",
        "prev": None,
    },
    "BL-20260622-01": {
        "version": "v2",
        "label": "第二轮（第二次描述·初步协调与澄清）",
        "notes_suffix": "-20260622-需求记录-v2",
        "date": "2026-06-22",
        "prev": "BL-20260605-01",
    },
}

STAKEHOLDERS = ['库管', '业务员', '采购', '财务', '老板']

# ============================================================
# DeepSeek 调用
# ============================================================
def call_deepseek(system_prompt, user_prompt, max_tokens=4000):
    data = json.dumps({
        "model": "deepseek-v4-flash",
        "messages": [
            {"role": "system", "content": system_prompt},
            {"role": "user", "content": user_prompt}
        ],
        "temperature": 0.3,
        "max_tokens": max_tokens
    }).encode("utf-8")
    req = urllib.request.Request(
        "https://api.deepseek.com/v1/chat/completions",
        data=data,
        headers={"Content-Type": "application/json", "Authorization": "Bearer " + DEEPSEEK_KEY},
        method="POST"
    )
    ctx = ssl.create_default_context()
    for a in range(1, 4):
        try:
            resp = urllib.request.urlopen(req, context=ctx, timeout=120)
            return json.loads(resp.read().decode("utf-8"))["choices"][0]["message"]["content"]
        except Exception as e:
            print(f"    [retry {a}/3] {str(e)[:60]}")
            if a < 3: time.sleep(2)
    return None

# ============================================================
# 工具函数
# ============================================================
def read_notes(baseline_key):
    """读取指定基线的 5 涉众需求记录"""
    cfg = BASELINES[baseline_key]
    notes_dir = os.path.join(KB_ROOT, "raw", "notes")
    records = {}
    for n in STAKEHOLDERS:
        fp = os.path.join(notes_dir, f"{n}{cfg['notes_suffix']}.md")
        if os.path.exists(fp):
            with open(fp, 'r', encoding='utf-8') as f:
                records[n] = f.read()
    return records

def extract_qa(content):
    m = re.search(r'##\s*(?:涉众回答|访谈回答|回答)\s*\n(.*)', content, re.DOTALL)
    if m: return m.group(1)
    qas = re.findall(r'###\s*Q\d+[:\s].*?(?=###|\Z)', content, re.DOTALL)
    if qas: return '\n'.join(qas)
    # v1 格式：### Q1: xxx
    qas2 = re.findall(r'###\s*Q\d+[:\s].*?(?=\n###|\Z)', content, re.DOTALL)
    if qas2: return '\n'.join(qas2)
    return content[-4000:]

def write(path, content):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        f.write(content)

def summary_of(records, limit=5000):
    parts = []
    for n, c in records.items():
        qa = extract_qa(c)
        parts.append(f"=== {n} ===\n{qa[:1500]}")
    return '\n\n'.join(parts)[:limit]

# ============================================================
# A2: 质量分析
# ============================================================
def run_a2(baseline_key, records, out_dir):
    print("\n[A2] 需求质量分析...")
    A2_ROLE = "资深软件需求质量分析师，15年经验，精通IEEE 830，擅长识别模糊/不一致/矛盾/冲突/不准确/不可行六类问题。"
    all_results = []
    for n in STAKEHOLDERS:
        if n not in records:
            continue
        qa = extract_qa(records[n])[:6000]
        print(f"  分析 {n}...", end=' ', flush=True)
        prompt = f"""请对「{n}」的需求记录进行六维质量检查。

【六维】模糊/不一致/矛盾/冲突/不准确/不可行

【输出】
## 一、{n} 需求问题清单
| 序号 | 问题类型 | 严重程度 | 问题描述 | 涉及原文 | 回退建议 |
|------|---------|---------|---------|---------|---------|

## 二、{n} 需求分类清单
| 业务域 | 需求关键词 | 优先级建议 | 质量评级 | 备注 |
|--------|-----------|-----------|---------|------|

## 三、{n} 判断分支
| 判断项 | 结果 |
|--------|------|
| 是否通过 | 通过/不通过 |
| 需回退需求 | （列出） |

每表至少5行。

【需求记录】
{qa}"""
        result = call_deepseek(A2_ROLE, prompt)
        status = "OK" if result else "FAIL"
        print(f"{status}")
        all_results.append({"stakeholder": n, "result": result, "ok": bool(result)})
        time.sleep(0.5)

    report = f"# A2 需求质量分析报告（{baseline_key}）\n\n"
    report += f"## 文档元数据\n| 属性 | 内容 |\n|------|------|\n"
    report += f"| 基线版本 | {baseline_key} |\n| 版本 | {BASELINES[baseline_key]['version']} |\n"
    report += f"| 分析维度 | 模糊/不一致/矛盾/冲突/不准确/不可行 |\n\n---\n\n"
    ok_n = sum(1 for r in all_results if r['ok'])
    report += f"**分析结果**: {ok_n}/{len(all_results)} 涉众成功\n\n---\n\n"
    for r in all_results:
        report += f"## {r['stakeholder']}\n\n{r['result'] or '[分析失败]'}\n\n---\n\n"

    write(os.path.join(out_dir, "A2_需求质量分析报告.md"), report)
    print(f"  -> {out_dir}/A2_需求质量分析报告.md")
    return report

# ============================================================
# A3: UML建模（PlantUML + SVG）
# ============================================================
def run_a3(baseline_key, records, out_dir):
    print("\n[A3] UML建模...")
    uml_dir = os.path.join(out_dir, "UML模型")
    os.makedirs(uml_dir, exist_ok=True)
    A3_ROLE = "资深软件建模专家，15年UML建模经验，精通PlantUML，擅长从需求生成用例图/活动图/时序图。"
    req_summary = summary_of(records, 5000)

    diagrams = [
        ("用例图", "系统用例图", f"""基于需求生成农资化肥经销管理系统用例图。5个参与者(库管/业务员/采购/财务/老板)，每人至少5个用例。严格PlantUML语法，用@startuml和@enduml包裹。\n\n【需求】\n{req_summary}\n\n只输出PlantUML代码。"""),
        ("FIFO出库活动图", "活动图", f"""生成化肥FIFO出库活动图。流程:销售订单->FIFO推荐批次->检查效期(90/30天)->拣货扫码->校验->正常出库/异常破损->库存扣减。用PlantUML活动图语法(start/if/stop)，@startuml包裹。只输出代码。"""),
        ("赊销开单活动图", "活动图", f"""生成销售赊销开单活动图。流程:选客户->校验信用额度->超限拦截/正常->匹配多级价格->选促销->校验库存->确认订单。PlantUML活动图语法，@startuml包裹。只输出代码。"""),
        ("跨部门协作时序图", "时序图", f"""生成跨部门协作时序图。参与者:业务员/销售系统/仓库系统/库管/财务系统/老板看板。流程:开单->信用校验->库存锁定->FIFO拣货->PDA确认->库存扣减->应收生成->看板更新->还款->核销。PlantUML时序图语法，@startuml包裹。只输出代码。"""),
    ]

    files = []
    for name, fname, prompt in diagrams:
        print(f"  生成 {name}...", end=' ', flush=True)
        result = call_deepseek(A3_ROLE, prompt)
        if result:
            m = re.search(r'(@startuml.*?@enduml)', result, re.DOTALL)
            if m:
                code = clean_plantuml(m.group(1))
                fname_safe = f"UML_{name}"
                write(os.path.join(uml_dir, f"{fname_safe}.puml"), code)
                svg = render_svg(code)
                if svg:
                    write(os.path.join(uml_dir, f"{fname_safe}.svg"), svg)
                    files.append(fname_safe)
                    print("OK (puml+svg)")
                else:
                    print("OK (puml, svg失败)")
            else:
                print("FAIL (无代码块)")
        else:
            print("FAIL")
        time.sleep(0.5)

    return uml_dir

# ============================================================
# A4: SRS生成
# ============================================================
def run_a4(baseline_key, records, uml_dir, out_dir):
    print("\n[A4] SRS生成...")
    A4_ROLE = "资深SRS撰写专家，15年经验，精通IEEE 830/GB/T 9385，擅长将需求转化为结构化SRS。"
    req_summary = summary_of(records, 6000)
    cfg = BASELINES[baseline_key]

    # 读取UML作为参考
    uml_text = ""
    if os.path.exists(uml_dir):
        for fn in sorted(os.listdir(uml_dir)):
            if fn.endswith('.puml'):
                with open(os.path.join(uml_dir, fn), 'r', encoding='utf-8') as f:
                    uml_text += f"\n=== {fn} ===\n{f.read()[:1000]}\n"

    srs_name = "SRS-初稿.md" if cfg['version'] == 'v1' else "SRS-正式版.md"

    print("  生成SRS正文...", end=' ', flush=True)
    prompt = f"""编写《农资化肥经销管理系统》SRS（{cfg['label']}）。

【需求摘要】
{req_summary}

【UML参考】
{uml_text[:2000]}

【格式——严格按IEEE 830】
# 1 引言（编制目的/文档范围/术语/业务背景）
# 2 总体描述（产品概述/Mermaid架构图/用户角色5个/运行环境/设计约束）
# 3 具体需求
## 3.1 库存管理（FR-INV-xxx，每条带优先级/参与角色/业务流程/业务规则/验收标准）
## 3.2 销售管理（FR-SALES-xxx）
## 3.3 采购管理（FR-PUR-xxx）
## 3.4 财务管理（FR-FIN-xxx）
## 3.5 经营决策（FR-BOSS-xxx）
## 3.6 非功能需求（性能/安全/可靠性/可维护性）
# 4 需求基线管理

每个模块至少5个FR条目。验收标准必须可量化。"""
    srs = call_deepseek(A4_ROLE, prompt, max_tokens=8000)
    print(f"{'OK' if srs else 'FAIL'} ({len(srs) if srs else 0} chars)")

    full_srs = f"""# 软件需求规格说明书（{"初稿" if cfg['version']=='v1' else "正式版"}）

**遵循标准**: GB/T 9385-2008、IEEE 830

## 文档头部信息
| 项目项 | 内容 |
|------|------|
| 文档名称 | 软件需求规格说明书（{"初稿" if cfg['version']=='v1' else "正式版"}） |
| 项目名称 | 农资化肥经销管理系统 |
| 项目编号 | 04 |
| 文档版本 | V{"0.5" if cfg["version"]=="v1" else "1.0"}.0 |
| 基线版本 | {baseline_key} |
| 版本阶段 | {cfg["label"]} |
| 编制人 | A4需求文档智能体 |
| 编制日期 | {cfg["date"]} |

---

{srs or "[SRS生成失败]"}

---

> **归档路径**: wiki/baselines/{baseline_key}/{srs_name}
"""
    write(os.path.join(out_dir, srs_name), full_srs)
    print(f"  -> {out_dir}/{srs_name}")
    return srs_name

# ============================================================
# A5: 需求验证
# ============================================================
def run_a5(baseline_key, records, out_dir, srs_name):
    print("\n[A5] 需求验证...")
    A5_ROLE = "资深需求验证专家，15年经验，精通一致性/完整性/可追溯性验证。"
    srs_path = os.path.join(out_dir, srs_name)
    srs_text = ""
    if os.path.exists(srs_path):
        with open(srs_path, 'r', encoding='utf-8') as f:
            srs_text = f.read()[:6000]

    v2_text = summary_of(records, 4000)
    print("  交叉验证...", end=' ', flush=True)
    prompt = f"""交叉验证 SRS 与原始涉众需求的一致性。

【原始涉众需求】
{v2_text}

【SRS节选】
{srs_text[:4000]}

【输出】
## 一致性问题清单
| 序号 | 问题类型 | SRS条目 | 原始需求 | 说明 |

## 验证结论
| 维度 | 结果 | 说明 |
| 可追溯性 | | |
| 完整性 | | |
| 准确性 | | |

## CCB建议
- 建议结论: 通过/退回获取/退回分析
- 理由:（说明）

每表至少3行。"""
    result = call_deepseek(A5_ROLE, prompt)
    print(f"{'OK' if result else 'FAIL'}")

    report = f"""# A5 需求验证报告（{baseline_key}）

## 文档元数据
| 属性 | 内容 |
|------|------|
| 基线版本 | {baseline_key} |
| 验证材料 | 原始需求 + SRS + UML |
| 验证维度 | 一致性/完整性/可追溯性 |

---

{result or '[验证失败]'}

---

## 下一步: CCB确认
- 通过 -> A6基线创立
- 退回获取 -> A1
- 退回分析 -> A2-A4
"""
    write(os.path.join(out_dir, "A5_需求验证报告.md"), report)
    print(f"  -> {out_dir}/A5_需求验证报告.md")

# ============================================================
# A6: 基线创立 + 需求差异
# ============================================================
def run_a6(baseline_key, out_dir):
    print("\n[A6] 基线创立 + 差异生成...")
    cfg = BASELINES[baseline_key]

    # 生成需求清单（从已生成的 SRS 提取或单独生成）
    print("  生成需求清单...", end=' ', flush=True)
    A6_ROLE = "资深需求基线管理专家，15年配置管理经验。"
    # 读取当前基线 SRS
    srs_name = "SRS-初稿.md" if cfg['version'] == 'v1' else "SRS-正式版.md"
    srs_path = os.path.join(out_dir, srs_name)
    srs_text = ""
    if os.path.exists(srs_path):
        with open(srs_path, 'r', encoding='utf-8') as f:
            srs_text = f.read()

    # 需求清单
    req_list_prompt = f"""从以下SRS提取完整需求清单。

【SRS】
{srs_text[:6000]}

【输出】需求全量清单表格:
| 需求ID | 需求名称 | 优先级 | 所属模块 |
至少20行。"""
    req_list = call_deepseek(A6_ROLE, req_list_prompt)
    list_md = f"# 需求清单（{baseline_key}）\n\n基线版本: {baseline_key}\n版本: {cfg['version']}\n\n---\n\n{req_list or '[生成失败]'}"
    write(os.path.join(out_dir, "需求清单.md"), list_md)
    print(f"{'OK' if req_list else 'FAIL'}")

    # 溯源矩阵
    print("  生成溯源矩阵...", end=' ', flush=True)
    rtm_prompt = f"""生成需求溯源矩阵(RTM)。

【SRS】
{srs_text[:5000]}

【输出】RTM表格:
| 行号 | 业务目标BR | 原始需求UR | UR来源涉众 | SRS需求FR/NFR/IFR | 需求名称 | 优先级 | 状态 |
至少25行，覆盖5涉众5模块。最后输出统计(总数/P0P1P2/覆盖)。"""
    rtm = call_deepseek(A6_ROLE, rtm_prompt)
    rtm_md = f"""# 需求溯源矩阵 RTM（{baseline_key}）

## 基线元数据
| 属性 | 内容 |
|------|------|
| 当前基线 | {baseline_key} |
| 版本 | {cfg['version']} |
| 状态 | 正式基线 |

---

{rtm or '[生成失败]'}
"""
    write(os.path.join(out_dir, "溯源矩阵.md"), rtm_md)
    print(f"{'OK' if rtm else 'FAIL'}")

    # 需求差异（与上一基线）
    diff_md = None
    if cfg['prev']:
        print(f"  生成需求差异（{cfg['prev']} -> {baseline_key}）...", end=' ', flush=True)
        prev_dir = os.path.join(KB_ROOT, "wiki", "baselines", cfg['prev'])
        prev_srs_name = "SRS-初稿.md" if BASELINES[cfg['prev']]['version'] == 'v1' else "SRS-正式版.md"
        prev_srs_path = os.path.join(prev_dir, prev_srs_name)
        prev_srs = ""
        if os.path.exists(prev_srs_path):
            with open(prev_srs_path, 'r', encoding='utf-8') as f:
                prev_srs = f.read()[:5000]

        diff_prompt = f"""对比两个基线版本的SRS，生成需求差异报告。

【{cfg['prev']} SRS（上一版本）】
{prev_srs}

【{baseline_key} SRS（当前版本）】
{srs_text[:5000]}

【输出】需求差异比对报告:

## 一、变更概要
| 变更类型 | 数量 | 说明 |
| 新增 | | |
| 修改 | | |
| 删除 | | |
| 未变更 | | |

## 二、新增需求
| 需求ID | 需求名称 | 所属模块 | 说明 |

## 三、修改需求
| 需求ID | 修改前 | 修改后 | 变更说明 |

## 四、删除需求
| 需求ID | 原内容 | 删除原因 |

## 五、关键演进
| 领域 | 上一版 | 当前版 | 演进说明 |

每表至少3行。"""
        diff = call_deepseek(A6_ROLE, diff_prompt)
        diff_md = f"""# 需求差异比对文档（{cfg['prev']} -> {baseline_key}）

## 文档元数据
| 属性 | 内容 |
|------|------|
| 上一基线 | {cfg['prev']}（{BASELINES[cfg['prev']]['version']}） |
| 当前基线 | {baseline_key}（{cfg['version']}） |
| 对比维度 | 新增/修改/删除/未变更 |

---

{diff or '[差异生成失败]'}
"""
        diff_name = f"需求差异-{cfg['prev'].replace('BL-','BL')}-{baseline_key.replace('BL-','BL')}.md"
        write(os.path.join(out_dir, diff_name), diff_md)
        print(f"{'OK' if diff else 'FAIL'} -> {diff_name}")

    # README
    readme = f"""# {baseline_key} 基线（{cfg['label']}）

## 基线信息
| 属性 | 内容 |
|------|------|
| 基线版本 | {baseline_key} |
| 版本 | {cfg['version']} - {cfg['label']} |
| 创建时间 | {cfg['date']} |
| 前序基线 | {cfg['prev'] or '无（初始基线）'} |
| 状态 | 正式封存 |

## 基线产物
- README.md（本文件）
- {srs_name}
- 需求清单.md
- 溯源矩阵.md
- A2_需求质量分析报告.md
- A5_需求验证报告.md
- UML模型/（PlantUML + SVG）
{"- " + diff_name if diff_md else ""}

## 生成链
A1涉众访谈 -> A2质量分析 -> A3 UML建模 -> A4 SRS -> A5验证 -> A6基线创立
"""
    write(os.path.join(out_dir, "README.md"), readme)
    print(f"  -> README.md")

# ============================================================
# 主流程
# ============================================================
def run_pipeline(baseline_key):
    if baseline_key not in BASELINES:
        print(f"未知基线: {baseline_key}")
        print(f"可选: {', '.join(BASELINES.keys())}")
        return

    cfg = BASELINES[baseline_key]
    out_dir = os.path.join(KB_ROOT, "wiki", "baselines", baseline_key)
    os.makedirs(out_dir, exist_ok=True)

    print("=" * 60)
    print(f"  基线运行: {baseline_key}")
    print(f"  版本: {cfg['version']} - {cfg['label']}")
    print(f"  输出: {out_dir}")
    print("=" * 60)

    # 读取需求
    print("\n[读取需求记录]")
    records = read_notes(baseline_key)
    print(f"  加载 {len(records)}/5 涉众: {', '.join(records.keys())}")
    if len(records) < 3:
        print("  [ERROR] 需求记录不足，请先运行A1获取")
        return

    # A2-A6
    run_a2(baseline_key, records, out_dir)
    uml_dir = run_a3(baseline_key, records, out_dir)
    srs_name = run_a4(baseline_key, records, uml_dir, out_dir)
    run_a5(baseline_key, records, out_dir, srs_name)
    run_a6(baseline_key, out_dir)

    print("\n" + "=" * 60)
    print(f"  完成: {baseline_key}")
    print(f"  产物目录: {out_dir}")
    if cfg['prev']:
        print(f"  已生成与 {cfg['prev']} 的需求差异")
    print("=" * 60)

if __name__ == "__main__":
    if len(sys.argv) < 2:
        print("用法: python src/run_baseline.py <baseline_key>")
        print(f"可选: {', '.join(BASELINES.keys())}")
        print("\n示例:")
        print("  python src/run_baseline.py BL-20260605-01  # v1基线")
        print("  python src/run_baseline.py BL-20260622-01  # v2基线(含v1->v2差异)")
    else:
        run_pipeline(sys.argv[1])
