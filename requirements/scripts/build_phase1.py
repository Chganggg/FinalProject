"""
============================================================================
 build_phase1.py -- v1提取 + v2网站获取
 农资化肥经销管理系统（选题04）

 用法: python build_phase1.py
 输出: raw/notes/{角色}-{日期}-需求记录-v{N}.md

 v1: 从 FirstRound/chat_loop_results(2).json 提取原始陈述
 v2: 从涉众网站 API 获取第二次描述（拆分短问题避免超时）
     如果 API 失败，输出具体问题供用户手动提问
============================================================================
"""
import json, os, urllib.request, ssl, sys, time

# Force UTF-8 output on Windows
if sys.platform == 'win32':
    try:
        sys.stdout.reconfigure(encoding='utf-8', errors='replace')
    except Exception:
        pass

BASE = os.path.dirname(os.path.abspath(__file__))
os.makedirs(os.path.join(BASE, 'raw', 'notes'), exist_ok=True)

# Dates: v1 JSON file is dated 2026-06-05, v2 website access is 2026-06-22
DATE_V1 = '20260605'
DATE_V2 = '20260622'
STAKEHOLDERS = ['库管', '业务员', '采购', '财务', '老板']

# ============================================================
# STEP 1: v1 -- 从 JSON 提取原始陈述
# ============================================================
print("=" * 60)
print("STEP 1: v1 第一轮提取（原始陈述，来源: FirstRound JSON）")
print("=" * 60)

JSON_PATH = os.path.join(BASE, 'FirstRound', 'chat_loop_results(2).json')
with open(JSON_PATH, 'r', encoding='utf-8') as f:
    v1_data = json.load(f)

v1_empty = {}
for role in STAKEHOLDERS:
    qas = v1_data.get(role, [])
    lines = []
    lines.append(f"# {role} -- 需求获取记录（v1 第一轮 原始陈述）")
    lines.append("")
    lines.append("## 文档元数据")
    lines.append("| 属性 | 内容 |")
    lines.append("|------|------|")
    lines.append(f"| 涉众角色 | {role} |")
    lines.append("| 项目名称 | 农资化肥经销管理系统（选题04） |")
    lines.append("| 对话阶段 | v1 第一次描述-原始陈述 |")
    lines.append("| 数据来源 | FirstRound/chat_loop_results(2).json |")
    lines.append(f"| 提取时间 | {DATE_V1} |")
    lines.append(f"| 问答数量 | {len(qas)} 轮 |")
    lines.append("")
    lines.append("---")
    lines.append("")

    empty_count = 0
    for i, qa in enumerate(qas):
        q = qa['question'].strip()
        a = qa['answer'].strip()
        lines.append(f"### Q{i+1}: {q}")
        lines.append("")
        if a:
            lines.append(a)
        else:
            lines.append("*(未回答/缺失)*")
            empty_count += 1
        lines.append("")
        lines.append("---")
        lines.append("")

    filename = f"{role}-{DATE_V1}-需求记录-v1.md"
    filepath = os.path.join(BASE, 'raw', 'notes', filename)
    with open(filepath, 'w', encoding='utf-8') as f:
        f.write('\n'.join(lines))
    v1_empty[role] = empty_count
    print(f"  [OK] {role}: {len(qas)}轮 (空{empty_count}) -> {filename}")

v1_total = sum(len(v1_data.get(r, [])) for r in STAKEHOLDERS)
v1_total_empty = sum(v1_empty.values())
print(f"  v1 summary: {v1_total} QA pairs, {v1_total_empty} empty answers")

# ============================================================
# STEP 2: v2 -- 访问网站 API（拆分短问题）
# ============================================================
print("\n" + "=" * 60)
print("STEP 2: v2 第二轮获取（第二次描述，来源: 涉众网站 API）")
print("=" * 60)

# Short questions (under 100 chars each) to avoid API timeout
V2_QUESTIONS = {
    '库管': [
        "请描述化肥入库管理流程：批次录入、库位编码绑定、PDA扫码、质检确认。出库管理：FIFO先进先出、批次锁定、扫码校验、破损隔离。",
        "请描述库存盘点方式（日盘/月盘/季盘）、库存预警机制（效期90天/30天分级预警、高低库存）、需要的报表类型、仓库安全管理需求。",
        "请描述与采购、销售、财务的协作流程、系统权限管理需求、移动端PDA操作需求、日常仓库管理的最大痛点。",
    ],
    '业务员': [
        "请描述化肥销售管理功能：客户开发与信息管理（农户档案、信用评级）、销售订单开单流程（信用额度校验、多级价格匹配、促销选择）、价格策略与折扣管理。",
        "请描述销售退货处理、客户对账与收款、销售业绩统计（多维排名、目标达成率）、客户关怀与回访需求。",
        "请描述与库管和财务的协作流程、移动办公需求、客户信用管理机制、销售过程中最大的痛点。",
    ],
    '采购': [
        "请描述化肥采购管理：供应商寻源与资质管理、采购计划与预算制定（按农时规律）、采购订单与合同管理（分批入库机制）。",
        "请描述采购入库跟踪与质检联动、采购退货处理（入库前拒收/入库后退货）、供应商绩效评估（价格/及时率/质量/服务）、采购成本分析。",
        "请描述与库管和财务的协作流程、化肥季节性采购特点、采购价格波动应对策略、采购工作中最大的痛点。",
    ],
    '财务': [
        "请描述化肥经销财务管理：应收账款管理（账龄分析、到期短信提醒、催收跟踪）、发票与税务管理（多税率13%/9%/6%/免税处理）。",
        "请描述批次成本核算（移动加权平均/先进先出法、补贴分摊）、利润分析、财务报表需求、农资补贴台账管理。",
        "请描述与采购、销售、库管的协作流程、农资行业特殊财务处理需求、财务审批流程、日常财务工作最大痛点。",
    ],
    '老板': [
        "请描述经营数据看板（老板驾驶舱、数据下钻）、利润与成本监控、库存周转率与库存资金占用监控的需求。",
        "请描述销售趋势分析（同比环比、多维度交叉对比）、客户与市场分析、员工绩效管理（多维排名、目标达成率）的需求。",
        "请描述风险预警（赊销额度刚性控制、账龄分层预警）、远程管理需求、决策支持需求、经营最大痛点、对系统的整体期望。",
    ],
}


def api_chat(stakeholder, question):
    """Call the stakeholder website API. Returns (success: bool, answer: str)."""
    url = 'https://210.34.148.101:5000/api/chat'
    payload = json.dumps({
        'project_id': '04',
        'stakeholder': stakeholder,
        'phase': 'v2',
        'question': question
    }).encode('utf-8')
    req = urllib.request.Request(
        url, data=payload,
        headers={'Content-Type': 'application/json; charset=utf-8'}
    )
    ctx = ssl.create_default_context()
    ctx.check_hostname = False
    ctx.verify_mode = ssl.CERT_NONE
    try:
        resp = urllib.request.urlopen(req, context=ctx, timeout=120)
        result = json.loads(resp.read().decode('utf-8'))
        answer = result.get('answer', '')
        if answer and len(answer) > 80:
            return True, answer
        else:
            return False, f"Short answer ({len(answer)} chars)"
    except Exception as e:
        return False, str(e)[:120]


v2_ok_count = 0
v2_fail_list = []
manual_help = []

for role in STAKEHOLDERS:
    questions = V2_QUESTIONS[role]
    all_answers = []
    all_ok = True

    for i, q in enumerate(questions):
        print(f"  {role} Q{i+1}/{len(questions)} ({len(q)} chars)...", end=' ', flush=True)
        ok, ans = api_chat(role, q)
        if ok:
            print(f"OK ({len(ans)} chars)")
            all_answers.append((q, ans))
        else:
            print(f"FAIL: {ans[:80]}")
            all_ok = False
            all_answers.append((q, f"*[API failed: {ans}]*"))
            manual_help.append((role, i+1, q))
        time.sleep(0.5)  # Small delay to avoid rate limiting

    # Write combined v2 file
    lines = []
    lines.append(f"# {role} -- 需求获取记录（v2 第二轮 第二次描述）")
    lines.append("")
    lines.append("## 文档元数据")
    lines.append("| 属性 | 内容 |")
    lines.append("|------|------|")
    lines.append(f"| 涉众角色 | {role} |")
    lines.append("| 项目名称 | 农资化肥经销管理系统（选题04） |")
    lines.append("| 对话阶段 | v2 第二次描述-初步协调与澄清 |")
    lines.append("| 数据来源 | 涉众对话平台 https://210.34.148.101:5000/project/04 |")
    lines.append(f"| 获取方式 | 网站API（{len(questions)}段短问题） |")
    lines.append(f"| 获取时间 | {DATE_V2} |")
    lines.append("")
    lines.append("---")
    lines.append("")

    for i, (q, a) in enumerate(all_answers):
        lines.append(f"## 第{i+1}段")
        lines.append("")
        lines.append(f"### 提问")
        lines.append(q)
        lines.append("")
        lines.append(f"### 回答")
        lines.append(a)
        lines.append("")
        lines.append("---")
        lines.append("")

    filepath = os.path.join(BASE, 'raw', 'notes', f'{role}-{DATE_V2}-需求记录-v2.md')
    with open(filepath, 'w', encoding='utf-8') as f:
        f.write('\n'.join(lines))

    if all_ok:
        print(f"  [OK] {role}: {len(questions)}/{len(questions)} success -> {role}-{DATE_V2}-需求记录-v2.md")
        v2_ok_count += 1
    else:
        print(f"  [PARTIAL] {role}: some failed -> {role}-{DATE_V2}-需求记录-v2.md")
        v2_fail_list.append(role)

# ============================================================
# STEP 3: Summary
# ============================================================
print("\n" + "=" * 60)
print("BUILD SUMMARY")
print("=" * 60)
print(f"v1: {len(STAKEHOLDERS)} stakeholders, {v1_total} QA pairs -> raw/notes/*-{DATE_V1}-需求记录-v1.md")
print(f"v2: {v2_ok_count} full success, {len(v2_fail_list)} partial -> raw/notes/*-{DATE_V2}-需求记录-v2.md")

if manual_help:
    print("\n" + "!" * 60)
    print(f"[HELP] {len(manual_help)} questions need manual input:")
    print("!" * 60)
    print("\nPlease open https://210.34.148.101:5000/project/04")
    print("Click each stakeholder, paste the question, and send me the answer.\n")
    for role, seg, q in manual_help:
        print(f"  [{role} Q{seg}]: {q[:120]}...")
        print()
else:
    print("\n[DONE] All v2 API calls successful!")

# Print file listing
print("\nraw/notes/ files:")
for f in sorted(os.listdir(os.path.join(BASE, 'raw', 'notes'))):
    path = os.path.join(BASE, 'raw', 'notes', f)
    print(f"  {f} ({os.path.getsize(path)} bytes)")
