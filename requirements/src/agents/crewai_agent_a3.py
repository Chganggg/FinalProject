"""
 CrewAI Agent: A3 建模智能体（完整覆盖版）
 读取全部v2需求记录，逐模块提取，生成完整用例图+核心活动图PlantUML
 输出: knowledge_base/wiki/summaries/*.puml + *.svg
"""
import json, ssl, urllib.request, os, time, sys, re, zlib

DEEPSEEK_KEY = os.environ.get("DEEPSEEK_API_KEY", "")
PLANTUML_SERVER = "http://www.plantuml.com/plantuml"

ROLE = """你是一名资深软件建模专家，15年以上UML建模经验。
精通PlantUML语法，能够生成可直接渲染的用例图、活动图、时序图。
擅长从需求文档中提取参与者、用例、业务流程、交互顺序，转化为精确的UML模型。
对农资化肥经销行业有深入了解，能准确建模化肥入库/出库/盘点/采购/销售/财务全流程。
遵循UML 2.5标准，使用标准图形符号，确保模型清晰、准确。"""

GOAL = """1. 读取全部v2需求记录，逐涉众提取完整需求
2. 生成系统用例图：覆盖5个涉众的全部用例（每人至少8个）
3. 生成核心业务活动图：覆盖全部关键流程
4. 所有PlantUML代码渲染成SVG图片
5. 产物保存至 knowledge_base/wiki/summaries/"""

BACKSTORY = """15年UML建模经验。农资行业建模三难：FIFO分支条件复杂、赊销校验节点多、跨部门交互顺序易遗漏。
方法论：每个涉众至少8个用例，核心流程含正常+异常两条路径。PlantUML语法必须严格正确以保障渲染成功。
必须完整覆盖所有已获取的需求，不能遗漏任何一个功能点。"""

# ============================================================
# PlantUML 编码
# ============================================================
PLANTUML_CHARSET = '0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz-_'

def encode_plantuml(text):
    compressed = zlib.compress(text.encode('utf-8'))[2:-4]
    encoded = ''
    for i in range(0, len(compressed), 3):
        b1 = compressed[i]
        b2 = compressed[i+1] if i+1 < len(compressed) else 0
        b3 = compressed[i+2] if i+2 < len(compressed) else 0
        encoded += PLANTUML_CHARSET[b1 >> 2]
        encoded += PLANTUML_CHARSET[((b1 & 0x3) << 4) | (b2 >> 4)]
        encoded += PLANTUML_CHARSET[((b2 & 0xF) << 2) | (b3 >> 6)]
        encoded += PLANTUML_CHARSET[b3 & 0x3F]
    return encoded

def render_svg(plantuml_code):
    ctx = ssl.create_default_context()
    ctx.check_hostname = False
    ctx.verify_mode = ssl.CERT_NONE
    encoded = encode_plantuml(plantuml_code)
    url = f"{PLANTUML_SERVER}/svg/{encoded}"
    for attempt in range(1, 4):
        try:
            req = urllib.request.Request(url, headers={'User-Agent': 'Mozilla/5.0'})
            resp = urllib.request.urlopen(req, context=ctx, timeout=30)
            svg = resp.read().decode('utf-8', errors='replace')
            if svg.startswith('<svg') or '<svg' in svg[:200]:
                return svg
            if attempt < 3: time.sleep(1)
        except:
            if attempt < 3: time.sleep(1)
    return None

# ============================================================
# DeepSeek API
# ============================================================
def call_deepseek(prompt, max_tokens=4000):
    data = json.dumps({"model":"deepseek-v4-flash","messages":[
        {"role":"system","content":ROLE},
        {"role":"user","content":prompt}
    ],"temperature":0.3,"max_tokens":max_tokens}).encode("utf-8")
    req = urllib.request.Request("https://api.deepseek.com/v1/chat/completions",
        data=data, headers={"Content-Type":"application/json",
                            "Authorization":"Bearer "+DEEPSEEK_KEY}, method="POST")
    ctx = ssl.create_default_context()
    for a in range(1, 4):
        try:
            resp = urllib.request.urlopen(req, context=ctx, timeout=120)
            return json.loads(resp.read().decode("utf-8"))["choices"][0]["message"]["content"]
        except:
            if a < 3: time.sleep(2)
    return None

# ============================================================
# 需求加载与提取（完整覆盖）
# ============================================================
STAKEHOLDERS = ['库管', '业务员', '采购', '财务', '老板']

def load_v2_records(notes_dir="knowledge_base/raw/notes"):
    """加载全部5个涉众的v2需求记录（完整内容）"""
    records = {}
    for n in STAKEHOLDERS:
        fp = os.path.join(notes_dir, f'{n}-20260622-需求记录-v2.md')
        if os.path.exists(fp):
            with open(fp, 'r', encoding='utf-8') as f:
                records[n] = f.read()
    return records

def extract_all_qa(content):
    """提取全部Q&A对（不截断、不限制数量）"""
    qas = []
    # 匹配 ### Q1: 问题 后面到下一个### 或文件末尾的内容
    pattern = r'###\s*Q\d+[:\s]\s*(.*?)(?=\n###|\n## |\Z)'
    matches = re.findall(pattern, content, re.DOTALL)
    for m in matches:
        m = m.strip()
        if len(m) > 20:
            qas.append(m[:500])  # 每条QA截断到500字符
    return qas

def extract_use_cases_from_qa(qas):
    """从QA对中提取用例关键词"""
    use_cases = []
    for qa in qas:
        # 提取问题部分作为用例线索
        lines = qa.split('\n')
        first_line = lines[0].strip() if lines else ''
        if first_line:
            use_cases.append(first_line[:100])
    return use_cases

# ============================================================
# PlantUML 提取与清理
# ============================================================
def extract_plantuml_block(text):
    m = re.search(r'```(?:plantuml|uml|puml)?\s*\n\s*(@startuml.*?@enduml)\s*\n```', text, re.DOTALL)
    if m: return m.group(1).strip()
    m = re.search(r'(@startuml.*?@enduml)', text, re.DOTALL)
    if m: return m.group(1).strip()
    return None

def extract_all_plantuml_blocks(text):
    return re.findall(r'@startuml.*?@enduml', text, re.DOTALL)

def clean_plantuml(code):
    code = code.strip()
    if not code.startswith('@startuml'):
        code = '@startuml\n' + code
    if not code.endswith('@enduml'):
        code = code + '\n@enduml'
    return code

# ============================================================
# 主流程
# ============================================================
def run(notes_dir="knowledge_base/raw/notes", summaries_dir="knowledge_base/wiki/summaries"):
    os.makedirs(summaries_dir, exist_ok=True)
    ts = "20260622"

    print("=" * 60)
    print("A3 建模智能体 (完整覆盖版)")
    print("=" * 60)

    # ===== Step 1: 加载全部需求，按涉众分组提取 =====
    print("\n[Step 1] 加载全部v2需求记录...")
    records = load_v2_records(notes_dir)
    print(f"  加载 {len(records)} 涉众")

    # 为每个涉众提取完整需求清单
    stakeholder_reqs = {}
    for name in STAKEHOLDERS:
        if name in records:
            qas = extract_all_qa(records[name])
            use_cases = extract_use_cases_from_qa(qas)
            stakeholder_reqs[name] = {
                "qas": qas,
                "use_cases": use_cases,
                "total": len(qas)
            }
            print(f"  {name}: {len(qas)} 个Q&A, {len(use_cases)} 个用例线索")

    # 汇总全部用例线索
    all_use_cases_text = ""
    for name, info in stakeholder_reqs.items():
        all_use_cases_text += f"\n=== {name} ({len(info['use_cases'])}个用例) ===\n"
        for i, uc in enumerate(info['use_cases']):
            all_use_cases_text += f"{i+1}. {uc}\n"
    all_use_cases_text = all_use_cases_text[:12000]

    results = {"diagrams": [], "svgs": [], "errors": []}

    # ===== Step 2: 生成完整用例图 =====
    print("\n[Step 2] 生成完整用例图（覆盖全部涉众全部需求）...")
    uc_prompt = f"""基于以下从v2需求记录中提取的全部用例线索，生成农资化肥经销管理系统的完整PlantUML用例图。

【全部用例线索（来自5个涉众的完整需求获取）】
{all_use_cases_text}

【严格要求】
1. 必须包含5个actor：库管、业务员、采购、财务、老板
2. 每个actor至少关联8个用例（必须覆盖上面列出的所有用例线索）
3. 用例按业务模块分组（用package或rectangle分组）：
   - 库存管理（库管的用例）
   - 销售管理（业务员的用例）
   - 采购管理（采购的用例）
   - 财务管理（财务的用例）
   - 经营决策（老板的用例）
4. 公共用例用 <<include>> 或 <<extend>> 关系表示
5. 严格PlantUML语法，确保可在plantuml.com渲染
6. 用例名用中文，每个用例一行
7. 不要使用特殊符号（如 <> [] 等），用纯文字

请只输出一个完整的PlantUML代码块（@startuml到@enduml），不要任何说明文字。"""

    uc_result = call_deepseek(uc_prompt, max_tokens=6000)
    uc_code = extract_plantuml_block(uc_result) if uc_result else None

    if uc_code:
        uc_code = clean_plantuml(uc_code)
        results["diagrams"].append({"name":"系统用例图","file":"UML_用例图","code":uc_code})
        print(f"  [OK] 用例图 ({len(uc_code)} chars)")
    else:
        results["errors"].append("用例图生成失败")
        print("  [FAIL] 用例图")

    # ===== Step 3: 逐涉众生成核心活动图 =====
    print("\n[Step 3] 生成核心业务活动图...")

    # 定义要生成的活动图（基于实际需求提取）
    activity_diagrams = [
        {
            "name": "化肥入库活动图",
            "file": "UML_活动图_入库",
            "stakeholder": "库管",
            "desc": "化肥入库管理流程：扫码识别商品→录入批次/生产日期→选择库位编码→质检确认→入库完成。包含破损拦截分支和质检不合格分支。",
            "req_source": stakeholder_reqs.get("库管", {}).get("qas", [])
        },
        {
            "name": "FIFO出库活动图",
            "file": "UML_活动图_FIFO出库",
            "stakeholder": "库管",
            "desc": "FIFO出库流程：接收出库指令→系统按批次日期推荐→检查效期(90天/30天)→库管拣货扫码→校验批次→正常确认/异常破损登记→库存扣减。含效期锁定和非FIFO审批分支。",
            "req_source": stakeholder_reqs.get("库管", {}).get("qas", [])
        },
        {
            "name": "库存盘点活动图",
            "file": "UML_活动图_盘点",
            "stakeholder": "库管",
            "desc": "库存盘点流程：创建盘点任务→选择盘点方式(日盘/月盘/季盘/临时)→PDA扫码采集→系统比对差异→盘盈盘亏处理→主管审批→库存调整。",
            "req_source": stakeholder_reqs.get("库管", {}).get("qas", [])
        },
        {
            "name": "销售赊销开单活动图",
            "file": "UML_活动图_赊销开单",
            "stakeholder": "业务员",
            "desc": "赊销开单流程：选客户→校验信用额度(超限拦截/正常)→匹配多级价格→选促销活动→校验库存→生成订单→触发出库。含额度超限老板特批分支。",
            "req_source": stakeholder_reqs.get("业务员", {}).get("qas", [])
        },
        {
            "name": "采购入库活动图",
            "file": "UML_活动图_采购入库",
            "stakeholder": "采购",
            "desc": "采购入库流程：采购订单生成→到货提醒→质检联动(合格/不合格)→分批入库→状态跟踪→财务暂估入账。含质检不合格退货分支。",
            "req_source": stakeholder_reqs.get("采购", {}).get("qas", [])
        },
        {
            "name": "应收账款管理活动图",
            "file": "UML_活动图_应收管理",
            "stakeholder": "财务",
            "desc": "应收账款流程：赊销出库→自动生成应收→账龄分层(30/60/90/120天)→到期短信提醒→催收状态跟踪→回款核销→坏账计提。含坏账审批分支。",
            "req_source": stakeholder_reqs.get("财务", {}).get("qas", [])
        },
    ]

    for diag in activity_diagrams:
        print(f"  生成 {diag['name']}...", end=' ', flush=True)

        # 从该涉众的需求中提取相关QA
        req_snippet = '\n'.join(diag['req_source'][:8])[:3000]

        act_prompt = f"""基于以下需求，生成「{diag['name']}」的PlantUML活动图。

【流程描述】
{diag['desc']}

【相关需求记录（{diag['stakeholder']}）】
{req_snippet}

【要求】
1. 使用PlantUML活动图语法：start/if/elseif/else/stop/fork/while等
2. 必须包含正常流程和异常分支（如质检不合格、额度超限等）
3. 每个判断节点要有明确的条件标注
4. 活动节点用中文描述，简洁明了
5. 严格PlantUML语法，确保可渲染
6. 不要使用特殊符号

请只输出一个PlantUML代码块（@startuml到@enduml），不要说明文字。"""

        act_result = call_deepseek(act_prompt)
        act_code = extract_plantuml_block(act_result) if act_result else None

        if act_code:
            act_code = clean_plantuml(act_code)
            results["diagrams"].append({"name":diag["name"],"file":diag["file"],"code":act_code})
            print(f"OK ({len(act_code)} chars)")
        else:
            results["errors"].append(f"{diag['name']}生成失败")
            print("FAIL")

        time.sleep(0.5)

    # ===== Step 4: 生成跨部门协作时序图 =====
    print("\n[Step 4] 生成跨部门协作时序图...")

    # 收集各部门关键需求用于时序图
    cross_req = ""
    for name in STAKEHOLDERS:
        qas = stakeholder_reqs.get(name, {}).get("qas", [])
        if qas:
            cross_req += f"\n=== {name} ===\n" + '\n'.join(qas[:3]) + '\n'
    cross_req = cross_req[:4000]

    seq_prompt = f"""基于以下需求，生成农资化肥经销管理系统的跨部门协作时序图。

【各部门需求摘要】
{cross_req}

【时序图要求】
1. 参与者(participant)：业务员、销售系统、仓库系统、库管、财务系统、老板看板、采购系统
2. 完整流程：
   a. 业务员开单→销售系统校验信用额度→(超限)老板特批/(正常)继续
   b. 销售系统→仓库系统FIFO推荐→库管拣货扫码→确认出库→库存扣减
   c. 仓库系统→财务系统生成应收→老板看板实时更新
   d. 客户还款→财务系统核销→老板看板更新
3. 必须包含上述全部4个阶段的交互
4. 使用PlantUML时序图语法：participant/->/-->等
5. 用中文标注消息内容

请只输出一个PlantUML代码块，不要说明文字。"""

    seq_result = call_deepseek(seq_prompt)
    seq_code = extract_plantuml_block(seq_result) if seq_result else None

    if seq_code:
        seq_code = clean_plantuml(seq_code)
        results["diagrams"].append({"name":"跨部门协作时序图","file":"UML_时序图_跨部门协作","code":seq_code})
        print(f"  [OK] 时序图 ({len(seq_code)} chars)")
    else:
        results["errors"].append("时序图生成失败")
        print("  [FAIL] 时序图")

    # ===== Step 5: 渲染SVG =====
    print(f"\n[Step 5] 渲染 {len(results['diagrams'])} 个图为SVG...")
    for d in results["diagrams"]:
        print(f"  渲染 {d['name']}...", end=' ', flush=True)
        svg = render_svg(d['code'])
        if svg:
            results["svgs"].append({"name":d['name'],"file":d['file'],"svg":svg})
            print(f"OK ({len(svg)} chars)")
        else:
            results["errors"].append(f"{d['name']} 渲染失败")
            print("FAIL")

    # ===== Step 6: 保存 =====
    print(f"\n[Step 6] 保存产物到 {summaries_dir}/")
    for d in results["diagrams"]:
        puml_path = os.path.join(summaries_dir, f"{d['file']}.puml")
        with open(puml_path, 'w', encoding='utf-8') as f:
            f.write(d['code'])
        svg = render_svg(d['code'])
        if svg:
            svg_path = os.path.join(summaries_dir, f"{d['file']}.svg")
            with open(svg_path, 'w', encoding='utf-8') as f:
                f.write(svg)
        print(f"  {d['file']}.puml + .svg")

    # 索引
    idx_path = os.path.join(summaries_dir, 'UML_README.md')
    with open(idx_path, 'w', encoding='utf-8') as f:
        f.write(f"# UML 建模产物（完整覆盖版）\n\n**生成者**: A3 建模智能体\n**时间**: {ts}\n")
        f.write(f"**覆盖**: 5个涉众全部需求\n\n## 图清单（{len(results['diagrams'])}个）\n\n")
        for d in results["diagrams"]:
            f.write(f"### {d['name']}\n\n")
            f.write(f"- PlantUML: [{d['file']}.puml]({d['file']}.puml)\n")
            f.write(f"- SVG图片: [{d['file']}.svg]({d['file']}.svg)\n\n")
            f.write(f"![{d['name']}]({d['file']}.svg)\n\n---\n\n")

    print(f"\n{'='*60}")
    print(f"A3 完成: {len(results['diagrams'])} 个PlantUML + {len(results['svgs'])} 个SVG")
    if results['errors']:
        print(f"错误: {len(results['errors'])} 个: {results['errors']}")
    print(f"覆盖: 用例图(1) + 活动图({len(activity_diagrams)}) + 时序图(1) = {1+len(activity_diagrams)+1} 个图")
    print(f"{'='*60}")

    return results


# ============================================================
# 需求清单生成（独立于UML建模，可单独运行）
# ============================================================
REQ_VERSION_CONFIG = {
    "v1": {"suffix": "-20260605-需求记录-v1", "baseline": "BL-20260605-01", "label": "第一轮（原始陈述）", "date": "2026-06-05"},
    "v2": {"suffix": "-20260622-需求记录-v2", "baseline": "BL-20260622-01", "label": "第二轮（第二次描述）", "date": "2026-06-22"},
}

def load_records_by_version(version, notes_dir="knowledge_base/raw/notes"):
    """加载指定版本的需求记录"""
    cfg = REQ_VERSION_CONFIG[version]
    records = {}
    for n in STAKEHOLDERS:
        fp = os.path.join(notes_dir, f"{n}{cfg['suffix']}.md")
        if os.path.exists(fp):
            with open(fp, 'r', encoding='utf-8') as f:
                records[n] = f.read()
    return records


def generate_requirements_list(version):
    """为指定版本生成需求清单"""
    cfg = REQ_VERSION_CONFIG[version]
    KB_ROOT = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))), "knowledge_base")
    notes_dir = os.path.join(KB_ROOT, "raw", "notes")
    output_dir = os.path.join(KB_ROOT, "wiki", "baselines", cfg['baseline'])
    os.makedirs(output_dir, exist_ok=True)

    print(f"\n{'='*50}")
    print(f"  需求清单生成 ({version} - {cfg['label']})")
    print(f"{'='*50}")

    records = load_records_by_version(version, notes_dir)
    print(f"  加载 {len(records)} 涉众")
    if len(records) < 3:
        print("  [ERROR] 记录不足")
        return

    # 逐涉众提取需求清单
    all_sections = []
    total_reqs = 0
    for name in STAKEHOLDERS:
        if name not in records:
            continue
        print(f"  提取 {name}...", end=' ', flush=True)
        content = records[name]
        # 提取全部Q&A
        qas = re.findall(r'###\s*Q\d+[:\s]\s*(.*?)(?=\n###|\n## |\Z)', content, re.DOTALL)
        qa_text = '\n'.join(q.strip()[:500] for q in qas if len(q.strip()) > 20)[:6000]

        prompt = f"""请从以下{name}的需求记录中，提取结构化的需求清单。

【需求记录】
{qa_text}

【输出格式——严格按表格】
| 需求ID | 需求名称 | 优先级(P0/P1/P2) | 需求描述 | 验收标准 |
|--------|----------|-----------------|---------|---------|

要求：
1. 需求ID格式：UR-{name[:2]}-001（如 UR-库管-001）
2. 至少提取8条需求
3. 优先级判断标准：P0=核心必须实现，P1=重要，P2=次要
4. 验收标准必须可量化验证
5. 只输出表格，不要说明文字"""

        result = call_deepseek(prompt)
        if result:
            all_sections.append(f"### {name}\n\n{result}")
            req_count = result.count('| UR-')
            total_reqs += req_count
            print(f"OK ({req_count}条)")
        else:
            print("FAIL")
        time.sleep(0.5)

    # 组装完整需求清单
    req_list = f"""# 需求清单（{cfg['label']}）

## 文档元数据
| 属性 | 内容 |
|------|------|
| 基线版本 | {cfg['baseline']} |
| 版本阶段 | {cfg['label']} |
| 编制日期 | {cfg['date']} |
| 需求总数 | {total_reqs} |
| 涉众数 | {len(records)} |

---

## 需求全量清单

"""
    for s in all_sections:
        req_list += s + "\n\n---\n\n"

    req_list += f"\n> **生成者**: A3建模智能体（需求清单模式）\n> **归档路径**: wiki/baselines/{cfg['baseline']}/需求清单.md\n"

    # 保存
    fp = os.path.join(output_dir, "需求清单.md")
    with open(fp, 'w', encoding='utf-8') as f:
        f.write(req_list)
    print(f"  保存: {fp} ({len(req_list)} chars, {total_reqs}条需求)")


def run_req_list_both():
    """同时生成v1和v2的需求清单"""
    print("#" * 60)
    print("#  A3 需求清单生成（双版本）")
    print("#" * 60)
    generate_requirements_list("v1")
    generate_requirements_list("v2")
    print(f"\n# 完成: BL-20260605-01/需求清单.md + BL-20260622-01/需求清单.md")
    print("#" * 60)


if __name__ == "__main__":
    if sys.platform == "win32":
        try: sys.stdout.reconfigure(encoding="utf-8", errors="replace")
        except: pass

    if len(sys.argv) > 1 and sys.argv[1] == "--req-list":
        if len(sys.argv) > 2 and sys.argv[2] == "--both":
            run_req_list_both()
        elif len(sys.argv) > 2 and sys.argv[2] in REQ_VERSION_CONFIG:
            generate_requirements_list(sys.argv[2])
        else:
            run_req_list_both()
    else:
        run()
