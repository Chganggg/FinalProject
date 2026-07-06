"""
 CrewAI Agent: A2 需求质量分析智能体（增强版）
 六维检测：模糊/不一致/矛盾/冲突/不准确/不可行
 检测出问题 -> 生成结构化回退反馈 -> A1重新获取（循环直到通过）
"""
import json, ssl, urllib.request, os, time, sys, re

DEEPSEEK_KEY = os.environ.get("DEEPSEEK_API_KEY", "")

# 加入feedback契约
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
from src.agents.feedback import (KB_ROOT, write_a2_feedback, read_a2_feedback,
                      clear_a2_feedback, STAKEHOLDERS)

ROLE = """你是一名资深软件需求质量分析师，15年以上需求工程质量控制经验，精通IEEE 830、GB/T 9385标准。
你严格、细致地从需求文档中识别六类质量问题，每个问题都给出具体的修改方向。
你不放过任何模糊、矛盾、不可行的需求——这些是开发阶段返工的根源。"""

# 六维检测的判定标准（基于SRS规范.md的"可验证、无歧义、可追溯"原则）
CHECK_CRITERIA = """【六维质量检测标准】请严格按以下标准逐条检查：

1. **模糊(Ambiguity)**：使用了不可量化的词汇。触发词：大概/尽量/快速/合适/一般/较多/适当/合理/及时/足够/相关/等等/酌情。正确写法必须带具体数值或明确范围（如"<=1秒"而非"快速"）。

2. **不一致(Inconsistency)**：同一概念在不同问题/不同涉众的描述中含义不同。如"账期"在不同处指30天还是90天。

3. **矛盾(Contradiction)**：同一涉众内部或不同涉众之间对同一功能的期望互相冲突。如业务员要求"赊销灵活可超额度"，老板要求"赊销刚性不可超额"。

4. **冲突(Conflict)**：需求与已知法规/行业规则/业务常识冲突。如农药销售记录保存<2年（法规要求>=2年）、化肥不设效期管理（业务常识冲突）。

5. **不准确(Inaccuracy)**：描述与农资化肥经销的实际业务流程不符或数据有误。如把化肥增值税写成9%（化肥应是13%）、把FIFO说成LIFO。

6. **不可行(Infeasibility)**：在中小型农资经销企业的技术条件和预算下难以实现。如要求全仓库机器人自动分拣、要求实时对接央行征信系统。

对每条问题，必须给出【具体修改方向】，让需求获取智能体(A1)知道该怎么重新提问。"""


def call_deepseek(prompt):
    data = json.dumps({"model": "deepseek-v4-flash",
                       "messages": [{"role": "system", "content": ROLE},
                                    {"role": "user", "content": prompt}],
                       "temperature": 0.2, "max_tokens": 4000}).encode("utf-8")
    req = urllib.request.Request("https://api.deepseek.com/v1/chat/completions",
        data=data, headers={"Content-Type": "application/json",
                            "Authorization": "Bearer " + DEEPSEEK_KEY}, method="POST")
    ctx = ssl.create_default_context()
    for a in range(1, 4):
        try:
            resp = urllib.request.urlopen(req, context=ctx, timeout=120)
            return json.loads(resp.read().decode("utf-8"))["choices"][0]["message"]["content"]
        except Exception as e:
            if a < 3: time.sleep(2)
    return None


def load_v2_records(notes_dir=None):
    if notes_dir is None:
        notes_dir = os.path.join(KB_ROOT, "raw", "notes")
    records = {}
    for n in STAKEHOLDERS:
        fp = os.path.join(notes_dir, f'{n}-20260622-需求记录-v2.md')
        if os.path.exists(fp):
            with open(fp, 'r', encoding='utf-8') as f:
                records[n] = f.read()
    return records


def extract_qa(content):
    m = re.search(r'##\s*(?:涉众回答|访谈回答|回答)\s*\n(.*)', content, re.DOTALL)
    if m: return m.group(1)
    qas = re.findall(r'###\s*Q\d+[:\s].*?(?=###|\Z)', content, re.DOTALL)
    if qas: return '\n'.join(qas)
    return content[-4000:]


def analyze_stakeholder(name, content, prev_feedback=None):
    """对单个涉众做六维检测，返回结构化结果

    Args:
        prev_feedback: 上一轮该涉众的问题（用于检查是否已修正）
    """
    qa = extract_qa(content)
    if len(qa) > 7000:
        qa = qa[:7000] + "\n...(截断)"

    prev_hint = ""
    if prev_feedback:
        prev_hint = f"\n\n【上一轮检测出的问题（请重点检查是否已修正）】\n{json.dumps(prev_feedback, ensure_ascii=False, indent=2)[:1500]}\n"

    prompt = f"""请对「{name}」的需求记录进行严格的六维质量检测。

{CHECK_CRITERIA}
{prev_hint}
【需求记录】
{qa}

【输出要求 —— 严格JSON格式】
请只输出一个JSON对象（不要markdown代码块标记，不要其他文字）：
{{
  "stakeholder": "{name}",
  "passed": true或false,
  "problems": [
    {{
      "type": "模糊/不一致/矛盾/冲突/不准确/不可行 之一",
      "severity": "高/中/低",
      "description": "具体问题描述",
      "source_text": "涉及的原文摘录",
      "suggestion": "给A1需求获取智能体的重新提问方向（要具体，比如'追问赊销额度的具体上限数值，而非用合理描述'）"
    }}
  ],
  "refetch_questions": [
    "针对上述问题，A1应该重新向{prev_feedback and name or '该涉众'}提出的具体问题1",
    "针对上述问题，A1应该重新提出的具体问题2"
  ]
}}

判定规则：只要存在任何"高"或"中"严重程度的问题，passed=false。
如果没有任何问题，problems为空数组，passed=true，refetch_questions为空数组。"""

    result = call_deepseek(prompt)
    if not result:
        return {"stakeholder": name, "passed": False,
                "problems": [{"type": "检测失败", "severity": "高",
                              "description": "API调用失败，无法检测",
                              "source_text": "", "suggestion": "重新运行A2"}],
                "refetch_questions": []}

    # 解析JSON（容忍markdown包裹）
    result = result.strip()
    result = re.sub(r'^```(?:json)?\s*', '', result)
    result = re.sub(r'\s*```$', '', result)
    try:
        parsed = json.loads(result)
        parsed["stakeholder"] = name
        return parsed
    except json.JSONDecodeError:
        # 提取JSON片段
        m = re.search(r'\{.*\}', result, re.DOTALL)
        if m:
            try:
                return json.loads(m.group(0))
            except:
                pass
        return {"stakeholder": name, "passed": False,
                "problems": [{"type": "解析失败", "severity": "高",
                              "description": "无法解析DeepSeek返回", "source_text": result[:300],
                              "suggestion": "重新运行A2"}],
                "refetch_questions": []}


def cross_check(records):
    """跨涉众交叉检测（不一致+矛盾）"""
    summaries = []
    for n in STAKEHOLDERS:
        if n in records:
            summaries.append(f"=== {n} ===\n{extract_qa(records[n])[:1200]}")
    combined = '\n\n'.join(summaries)[:6000]

    prompt = f"""对5个涉众的需求做交叉检测，重点查跨涉众的【不一致】和【矛盾】。

{CHECK_CRITERIA}

【5涉众需求摘要】
{combined}

【输出 —— 严格JSON】
{{
  "cross_problems": [
    {{
      "type": "不一致/矛盾",
      "stakeholders": ["涉众A","涉众B"],
      "description": "具体不一致/矛盾点",
      "suggestion": "协调建议及哪方需重新获取"
    }}
  ]
}}
只输出JSON。"""

    result = call_deepseek(prompt)
    if not result:
        return {"cross_problems": []}
    result = result.strip()
    result = re.sub(r'^```(?:json)?\s*', '', result)
    result = re.sub(r'\s*```$', '', result)
    try:
        return json.loads(result)
    except:
        return {"cross_problems": []}


def run(iteration=None, output_dir=None):
    if output_dir is None:
        output_dir = os.path.join(KB_ROOT, "wiki", "baselines", "BL-20260622-01")
    os.makedirs(output_dir, exist_ok=True)
    ts = "20260622"

    # ---- 自动递增迭代次数 ----
    if iteration is None:
        prev = read_a2_feedback()
        iteration = (prev.get("iteration", 0) + 1) if prev else 1

    print("=" * 60)
    print(f"A2 需求质量分析智能体（第{iteration}轮）")
    print("=" * 60)

    print(f"\n[Step 1] 加载 v2 需求记录...")
    records = load_v2_records()
    print(f"  加载 {len(records)}/5 涉众")
    if len(records) < 3:
        print("  [ERROR] 需求记录不足")
        return {"overall_pass": False, "reason": "需求不足"}

    # 读取上一轮反馈（用于检查是否已修正）
    prev_feedback = read_a2_feedback() if iteration > 1 else None
    prev_failed = prev_feedback.get("failed_stakeholders", {}) if prev_feedback else {}

    print(f"\n[Step 2] 逐涉众六维检测...")
    stakeholder_results = {}
    passed, failed = [], {}
    for name in STAKEHOLDERS:
        if name not in records:
            continue
        print(f"  检测 {name}...", end=' ', flush=True)
        result = analyze_stakeholder(name, records[name], prev_failed.get(name))
        stakeholder_results[name] = result
        if result.get("passed"):
            passed.append(name)
            print(f"PASS (0问题)")
        else:
            probs = result.get("problems", [])
            failed[name] = {
                "problems": probs,
                "refetch_questions": result.get("refetch_questions", [])
            }
            print(f"FAIL ({len(probs)}个问题)")

    print(f"\n[Step 3] 跨涉众交叉检测...")
    cross = cross_check(records)
    cross_probs = cross.get("cross_problems", [])
    print(f"  发现 {len(cross_probs)} 个跨涉众问题")
    # 跨涉众问题也归入相关涉众的failed
    for cp in cross_probs:
        for sk in cp.get("stakeholders", []):
            if sk in records and sk not in failed:
                failed[sk] = {"problems": [cp], "refetch_questions": [cp.get("suggestion", "")]}
            elif sk in failed:
                failed[sk]["problems"].append(cp)

    overall_pass = len(failed) == 0

    # 写反馈契约（A1据此回退）
    feedback = write_a2_feedback(passed, failed, overall_pass, iteration)

    # 生成报告（避免嵌套f-string，用拼接）
    report_path = os.path.join(output_dir, "A2_需求质量分析报告.md")
    conclusion = "通过 -> 进入A3建模" if overall_pass else "不通过 -> 回退A1重新获取"
    passed_str = ', '.join(passed) if passed else '无'
    failed_str = ', '.join(failed.keys()) if failed else '无'

    if overall_pass:
        rollback_section = "无回退，全部需求通过。"
    else:
        rollback_lines = []
        for n, f in failed.items():
            types = ', '.join(set(p.get('type', '?') for p in f.get('problems', [])))
            rollback_lines.append("| {} | {} | {} | A1 |".format(n, len(f.get('problems', [])), types))
        rollback_section = "## 回退清单（需返回需求获取阶段A1）\n\n> 以下涉众的需求不符合要求，已生成结构化反馈。A1将根据「重新提问方向」重新获取需求，然后再次运行A2，直到全部通过。\n\n| 涉众 | 问题数 | 主要问题类型 | 回退至 |\n|------|--------|------------|--------|\n" + '\n'.join(rollback_lines)

    report = f"""# A2 需求质量分析报告（第{iteration}轮）

## 文档元数据
| 属性 | 内容 |
|------|------|
| 分析轮次 | 第{iteration}轮 |
| 分析维度 | 模糊/不一致/矛盾/冲突/不准确/不可行 |
| 涉众数 | {len(records)} |

## 全局判断分支

| 判断项 | 结果 |
|--------|------|
| **整体结论** | {conclusion} |
| 通过涉众 | {passed_str} |
| 需回退涉众 | {failed_str} |

{rollback_section}

---

## 逐涉众检测结果

"""
    for name in STAKEHOLDERS:
        if name not in stakeholder_results:
            continue
        r = stakeholder_results[name]
        report += f"### {name}（{'通过' if r.get('passed') else '不通过'}）\n\n"
        probs = r.get("problems", [])
        if probs:
            report += "| 类型 | 严重程度 | 问题 | 原文 | A1重新提问方向 |\n|------|---------|------|------|--------------|\n"
            for p in probs:
                report += f"| {p.get('type','')} | {p.get('severity','')} | {p.get('description','')} | {p.get('source_text','')[:60]} | {p.get('suggestion','')} |\n"
            rf = r.get("refetch_questions", [])
            if rf:
                report += f"\n**A1重新提问清单：**\n"
                for i, q in enumerate(rf):
                    report += f"{i+1}. {q}\n"
        else:
            report += "无问题。\n"
        report += "\n---\n\n"

    if cross_probs:
        report += "## 跨涉众交叉检测结果\n\n| 类型 | 涉及涉众 | 问题 | 协调建议 |\n|------|---------|------|---------|\n"
        for cp in cross_probs:
            report += f"| {cp.get('type','')} | {', '.join(cp.get('stakeholders',[]))} | {cp.get('description','')} | {cp.get('suggestion','')} |\n"

    report += f"\n> 反馈文件: `wiki/feedback/A2_rollback_feedback.json`\n> 下一阶段: {'A3建模' if overall_pass else 'A1回退重新获取'}\n"
    with open(report_path, 'w', encoding='utf-8') as f:
        f.write(report)

    if overall_pass:
        clear_a2_feedback()
        print(f"\n[PASS] 全部通过 -> A3建模")

    print(f"\n{'='*60}")
    print(f"  {'PASS' if overall_pass else 'FAIL'}: 通过{len(passed)}/回退{len(failed)}")
    print(f"{'='*60}")
    return {"overall_pass": overall_pass, "passed": passed, "failed": failed,
            "feedback": feedback, "stakeholder_results": stakeholder_results}


if __name__ == "__main__":
    if sys.platform == "win32":
        try: sys.stdout.reconfigure(encoding="utf-8", errors="replace")
        except: pass
    run()
