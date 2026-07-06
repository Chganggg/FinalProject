"""
 CrewAI Agent: A6 需求基线智能体（双版本版）
 功能1: 为已有基线目录生成溯源矩阵（v1→BL01, v2→BL02）
 功能2: CCB通过后创立新基线（复制文档+生成RTM）
"""
import json, ssl, urllib.request, os, time, sys, re, shutil

DEEPSEEK_KEY = os.environ.get("DEEPSEEK_API_KEY", "")
PROJECT_ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
KB = os.path.join(PROJECT_ROOT, "knowledge_base")

ROLE = """你是一名资深需求基线管理专家，15年以上配置管理经验。
精通需求基线创立、版本管控、溯源矩阵(RTM)生成。
擅长将分散的需求制品（SRS、UML、需求清单）整合为可追溯的基线包。
严格遵循GB/T 8567、IEEE 830的基线管理规范。
你能生成精确的需求溯源矩阵，建立BR→UR→FR→NFR→IFR全链路追溯。"""

GOAL = """1. 为v1和v2基线分别生成溯源矩阵
2. CCB通过后可创立新基线（复制SRS+需求清单+UML）
3. 溯源矩阵覆盖全部需求条目"""

BACKSTORY = """15年配置管理经验。基线管理铁律：版本一旦封存，永不修改。
每条SRS功能需求(FR)必须能追溯到原始涉众需求(UR)，UR追溯到业务目标(BR)。"""

STAKEHOLDERS = ['库管', '业务员', '采购', '财务', '老板']

VERSION_CONFIG = {
    "v1": {"suffix": "-20260605-需求记录-v1", "baseline": "BL-20260605-01", "label": "第一轮（原始陈述）", "srs_names": ["SRS-正式版.md", "SRS-初稿.md"]},
    "v2": {"suffix": "-20260622-需求记录-v2", "baseline": "BL-20260622-01", "label": "第二轮（第二次描述）", "srs_names": ["SRS-正式版.md", "SRS-初稿.md"]},
}


def call_deepseek(prompt, max_tokens=4000):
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
            resp = urllib.request.urlopen(req, context=ctx, timeout=120)
            return json.loads(resp.read().decode("utf-8"))["choices"][0]["message"]["content"]
        except:
            if a < 3: time.sleep(2)
    return None


def load_records(version):
    """加载指定版本的需求记录"""
    cfg = VERSION_CONFIG[version]
    notes_dir = os.path.join(KB, "raw", "notes")
    records = {}
    for n in STAKEHOLDERS:
        fp = os.path.join(notes_dir, f"{n}{cfg['suffix']}.md")
        if os.path.exists(fp):
            with open(fp, 'r', encoding='utf-8') as f:
                records[n] = f.read()
    return records


def load_srs(version):
    """加载指定版本的SRS"""
    cfg = VERSION_CONFIG[version]
    bl_dir = os.path.join(KB, "wiki", "baselines", cfg['baseline'])
    for srs_name in cfg['srs_names']:
        fp = os.path.join(bl_dir, srs_name)
        if os.path.exists(fp):
            with open(fp, 'r', encoding='utf-8') as f:
                return f.read()
    return ""


def load_req_list(version):
    """加载需求清单"""
    cfg = VERSION_CONFIG[version]
    fp = os.path.join(KB, "wiki", "baselines", cfg['baseline'], "需求清单.md")
    if os.path.exists(fp):
        with open(fp, 'r', encoding='utf-8') as f:
            return f.read()
    return ""


def generate_rtm(version):
    """为指定版本生成溯源矩阵"""
    cfg = VERSION_CONFIG[version]
    records = load_records(version)
    srs_text = load_srs(version)
    req_list = load_req_list(version)

    # 提取需求摘要
    req_summary = ""
    for n in STAKEHOLDERS:
        if n in records:
            qas = re.findall(r'###\s*Q\d+[:\s]\s*(.*?)(?=\n###|\n## |\Z)', records[n], re.DOTALL)
            qa_texts = [q.strip()[:200] for q in qas if len(q.strip()) > 20]
            req_summary += f"\n=== {n} ===\n" + '\n'.join(f"- {qa}" for qa in qa_texts[:8]) + '\n'
    req_summary = req_summary[:8000]

    prompt = f"""请生成农资化肥经销管理系统（{cfg['label']}）的需求溯源矩阵(RTM)。

【原始涉众需求摘要】
{req_summary}

【SRS功能需求节选】
{srs_text[:6000]}

【需求清单节选】
{req_list[:3000]}

【输出格式 —— 严格按RTM规范】
按以下表格生成溯源矩阵，包含完整追溯链路：

| 行号 | 业务目标(BR) | 原始需求(UR) | UR来源涉众 | SRS需求(FR/NFR/IFR) | SRS需求名称 | 优先级 | 本次状态 |
|------|-------------|-------------|-----------|---------------------|------------|--------|---------|

要求：
1. 业务目标 BR-SYS-001格式
2. 原始需求 UR-模块缩写-xxx，来源涉众
3. SRS需求 FR-INV/SALES/PUR/FIN/BOSS-xxx 或 NFR-xxx 或 IFR-xxx
4. 本次状态统一为"新增"（初始基线）
5. 至少覆盖30条需求条目，覆盖5个涉众5个模块
6. 每条必须有明确的追溯关系

最后输出统计：
- 总需求数
- P0/P1/P2分布
- 涉众覆盖
- 模块覆盖"""

    print(f"  调用DeepSeek生成RTM...", end=' ', flush=True)
    result = call_deepseek(prompt, max_tokens=6000)
    print(f"{'OK' if result else 'FAIL'} ({len(result) if result else 0} chars)")
    return result


def run_rtm(version):
    """为指定版本生成溯源矩阵并保存到对应基线目录"""
    cfg = VERSION_CONFIG[version]
    bl_dir = os.path.join(KB, "wiki", "baselines", cfg['baseline'])
    os.makedirs(bl_dir, exist_ok=True)
    ts = time.strftime('%Y-%m-%d')

    print(f"\n{'='*50}")
    print(f"  A6 溯源矩阵生成 ({version} - {cfg['label']})")
    print(f"  目标: {bl_dir}/溯源矩阵.md")
    print(f"{'='*50}")

    print(f"\n[Step 1] 加载材料...")
    records = load_records(version)
    srs = load_srs(version)
    req_list = load_req_list(version)
    print(f"  需求记录: {len(records)} 涉众")
    print(f"  SRS: {len(srs)} chars")
    print(f"  需求清单: {len(req_list)} chars")

    print(f"\n[Step 2] 生成溯源矩阵...")
    rtm_content = generate_rtm(version)

    if rtm_content:
        full_rtm = f"""# 需求溯源矩阵 RTM（{cfg['label']}）

## 基线元数据
| 属性 | 内容 |
|------|------|
| 当前基线版本 | {cfg['baseline']} |
| 版本阶段 | {cfg['label']} |
| 生成时间 | {ts} |
| 生成主体 | A6 需求基线智能体 |
| 文档状态 | 正式基线 |

---

{rtm_content}

---

> **归档路径**: `wiki/baselines/{cfg['baseline']}/溯源矩阵.md`
> **关联规范**: 需求溯源矩阵（RTM）规范.md
"""
        rtm_path = os.path.join(bl_dir, "溯源矩阵.md")
        with open(rtm_path, 'w', encoding='utf-8') as f:
            f.write(full_rtm)
        print(f"\n  保存: {rtm_path} ({len(full_rtm)} chars)")
    else:
        print(f"\n  [FAIL] RTM生成失败")

    return rtm_content


def run_rtm_both():
    """同时生成v1和v2的溯源矩阵"""
    print("#" * 60)
    print("#  A6 双版本溯源矩阵生成")
    print("#" * 60)
    run_rtm("v1")
    run_rtm("v2")
    print(f"\n# 完成:")
    print(f"#  BL-20260605-01/溯源矩阵.md")
    print(f"#  BL-20260622-01/溯源矩阵.md")
    print("#" * 60)


def check_ccb_approved():
    """检查CCB是否通过"""
    for path in [
        os.path.join(KB, "wiki", "feedback", "A5_ccb_status.json"),
        os.path.join(PROJECT_ROOT, "docs", "agents", "A5_ccb_status.json"),
    ]:
        if os.path.exists(path):
            with open(path, 'r', encoding='utf-8') as f:
                data = json.load(f)
            return data.get('ccb_decision') == 'approved'
    return False


def get_next_baseline_version(baselines_dir):
    today = time.strftime('%Y%m%d')
    existing = [d for d in os.listdir(baselines_dir) if d.startswith(f'BL-{today}-')] if os.path.exists(baselines_dir) else []
    seq = len(existing) + 1
    return f"BL-{today}-{seq:02d}"


def run_new_baseline(version="v2"):
    """CCB通过后创立新基线（复制文档+生成RTM）"""
    baselines_dir = os.path.join(KB, "wiki", "baselines")

    print("=" * 60)
    print("A6 创立新基线")
    print("=" * 60)

    # Step 1: 检查CCB
    print("\n[Step 1] 检查CCB...")
    if not check_ccb_approved():
        print("  [BLOCKED] CCB未通过")
        return {"status": "blocked"}
    print("  [OK] CCB已通过")

    # Step 2: 创建新基线目录
    bl_version = get_next_baseline_version(baselines_dir)
    bl_dir = os.path.join(baselines_dir, bl_version)
    os.makedirs(os.path.join(bl_dir, 'UML模型'), exist_ok=True)
    print(f"\n[Step 2] 新基线: {bl_version}")

    # Step 3: 复制文档
    cfg = VERSION_CONFIG[version]
    src_dir = os.path.join(baselines_dir, cfg['baseline'])
    print(f"\n[Step 3] 复制文档 from {cfg['baseline']}...")
    copied = []
    for fn in os.listdir(src_dir):
        fp = os.path.join(src_dir, fn)
        if os.path.isfile(fp) and fn.endswith('.md'):
            shutil.copy2(fp, os.path.join(bl_dir, fn))
            copied.append(fn)
            print(f"  + {fn}")
    # UML
    summaries = os.path.join(KB, "wiki", "summaries")
    if os.path.exists(summaries):
        for fn in os.listdir(summaries):
            if fn.endswith(('.puml', '.svg')):
                shutil.copy2(os.path.join(summaries, fn), os.path.join(bl_dir, 'UML模型', fn))
                copied.append(f"UML模型/{fn}")
    print(f"  共复制 {len(copied)} 个文件")

    # Step 4: 生成RTM
    print(f"\n[Step 4] 生成溯源矩阵...")
    rtm = generate_rtm(version)
    if rtm:
        rtm_path = os.path.join(bl_dir, '溯源矩阵.md')
        with open(rtm_path, 'w', encoding='utf-8') as f:
            f.write(f"# 需求溯源矩阵 RTM\n\n## 基线: {bl_version}\n\n{rtm}\n")
        print(f"  + 溯源矩阵.md")

    # Step 5: README
    readme = f"# {bl_version} 正式基线\n\n| 属性 | 内容 |\n|------|------|\n| 基线版本 | {bl_version} |\n| 来源 | {cfg['baseline']} ({cfg['label']}) |\n| 创建时间 | {time.strftime('%Y-%m-%d')} |\n| 状态 | 正式封存 |\n\n## 产物\n" + '\n'.join(f"- {c}" for c in copied)
    with open(os.path.join(bl_dir, 'README.md'), 'w', encoding='utf-8') as f:
        f.write(readme)

    print(f"\n{'='*60}")
    print(f"  新基线创立完成: {bl_version}")
    print(f"{'='*60}")
    return {"status": "done", "baseline": bl_version}


if __name__ == "__main__":
    if sys.platform == "win32":
        try: sys.stdout.reconfigure(encoding="utf-8", errors="replace")
        except: pass

    if len(sys.argv) > 1 and sys.argv[1] == "--rtm-both":
        run_rtm_both()
    elif len(sys.argv) > 1 and sys.argv[1] == "--rtm":
        ver = sys.argv[2] if len(sys.argv) > 2 else "v2"
        run_rtm(ver)
    elif len(sys.argv) > 1 and sys.argv[1] == "--new-baseline":
        run_new_baseline(sys.argv[2] if len(sys.argv) > 2 else "v2")
    else:
        print("用法:")
        print("  python crewai_agent_a6.py --rtm-both       # 为v1+v2分别生成溯源矩阵")
        print("  python crewai_agent_a6.py --rtm v1         # 仅v1溯源矩阵")
        print("  python crewai_agent_a6.py --rtm v2         # 仅v2溯源矩阵")
        print("  python crewai_agent_a6.py --new-baseline v2 # CCB通过后创立新基线")
