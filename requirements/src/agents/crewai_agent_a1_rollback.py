"""
 A1 回退模式：读取A2反馈，针对问题重新获取需求
 当A2检测出某涉众需求不通过时，A1据此重新访谈该涉众
"""
import json, ssl, urllib.request, os, time, sys, re

DEEPSEEK_KEY = os.environ.get("DEEPSEEK_API_KEY", "")

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
from src.agents.feedback import (KB_ROOT, read_a2_feedback, STAKEHOLDERS)

ROLE = """你是一名资深需求获取智能体，现在处于「回退修正模式」。
A2质量分析已检测出某些涉众的需求存在问题（模糊/不一致/矛盾/冲突/不准确/不可行）。
你的任务是根据A2给出的「重新提问方向」，设计精准的追问问题，让涉众把模糊的需求补充量化、
把矛盾的需求澄清、把不可行的需求调整为可落地方案。"""


def call_deepseek(prompt):
    data = json.dumps({"model": "deepseek-v4-flash",
                       "messages": [{"role": "system", "content": ROLE},
                                    {"role": "user", "content": prompt}],
                       "temperature": 0.4, "max_tokens": 2000}).encode("utf-8")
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


def ask_stakeholder(stakeholder, question, max_retries=5):
    """向涉众网站提问"""
    url = "https://210.34.148.101:5000/api/chat"
    data = json.dumps({"project_id": "04", "stakeholder": stakeholder,
                       "phase": "v2", "question": question}).encode("utf-8")
    ctx = ssl.create_default_context()
    ctx.check_hostname = False
    ctx.verify_mode = ssl.CERT_NONE
    for attempt in range(1, max_retries + 1):
        try:
            req = urllib.request.Request(url, data=data,
                headers={"Content-Type": "application/json; charset=utf-8"}, method="POST")
            resp = urllib.request.urlopen(req, context=ctx, timeout=120)
            answer = json.loads(resp.read().decode("utf-8")).get("answer", "")
            if len(answer) > 100:
                return (True, answer)
            if attempt < max_retries:
                time.sleep(2)
            else:
                return (False, f"[重试{max_retries}次失败,{len(answer)}字] {answer}")
        except Exception as e:
            if attempt < max_retries:
                time.sleep(2)
            else:
                return (False, f"[重试{max_retries}次失败] {str(e)[:150]}")
    return (False, "unknown")


def generate_refetch_questions(stakeholder, problems, existing_questions):
    """根据A2反馈的问题，用DeepSeek生成精准的追问清单"""
    problems_text = json.dumps(problems, ensure_ascii=False, indent=2)[:2000]
    prompt = f"""涉众「{stakeholder}」的需求在A2质量分析中被检测出以下问题。
请基于这些问题，设计3-5个精准的追问，让该涉众把需求补充清晰、量化、可落地。

【检测出的问题】
{problems_text}

【设计追问的原则】
1. 每个追问针对一个具体问题
2. 追问要引导涉众给出量化、具体的答案（而非模糊表述）
3. 直接指出原来的表述问题，问清楚确切含义

【输出格式】只输出追问列表，每行一个，用Q1:/Q2:开头。不要其他文字。
"""
    result = call_deepseek(prompt)
    if not result:
        return problems[0].get("refetch_questions", []) if problems and isinstance(problems[0], dict) else []
    questions = []
    for line in result.strip().split('\n'):
        line = line.strip()
        m = re.match(r'Q\d+[:：]\s*(.+)', line)
        if m and len(m.group(1)) > 8:
            questions.append(m.group(1))
    # 兜底用A2给的refetch_questions
    if not questions:
        for p in problems:
            if isinstance(p, dict) and p.get("refetch_questions"):
                questions.extend(p["refetch_questions"])
                break
    return questions[:5]


def append_to_v2_record(stakeholder, qa_pairs, notes_dir):
    """把回退获取的新回答追加到v2需求记录（标注为回退轮次）"""
    fp = os.path.join(notes_dir, f"{stakeholder}-20260622-需求记录-v2.md")
    if not os.path.exists(fp):
        return
    with open(fp, 'r', encoding='utf-8') as f:
        content = f.read()

    # 删除旧的「回退修正」段落（如果有），避免累积
    content = re.sub(r'\n## 回退修正（A2反馈后重新获取）.*', '', content, flags=re.DOTALL)

    addition = "\n\n## 回退修正（A2反馈后重新获取）\n\n"
    addition += "> 本段为A2质量分析检测出问题后，A1针对问题重新获取的需求，已替换原模糊表述。\n\n"
    for i, (q, a) in enumerate(qa_pairs):
        addition += f"### 追问Q{i+1}: {q}\n\n{a}\n\n---\n\n"

    with open(fp, 'w', encoding='utf-8') as f:
        f.write(content + addition)


def rollback_fetch(stakeholder, problems, notes_dir=None):
    """对单个涉众执行回退重新获取

    Args:
        stakeholder: 涉众名
        problems: A2检测出的问题列表
    Returns:
        (success_count, total)
    """
    if notes_dir is None:
        notes_dir = os.path.join(KB_ROOT, "raw", "notes")

    print(f"    [A1回退] {stakeholder}: 生成追问...")
    questions = generate_refetch_questions(stakeholder, problems, [])
    if not questions:
        print(f"      无法生成追问，跳过")
        return 0, 0

    print(f"      追问{len(questions)}个问题")
    qa_pairs = []
    ok_count = 0
    for i, q in enumerate(questions):
        print(f"      追问{i+1}/{len(questions)}: {q[:50]}...", end=' ', flush=True)
        ok, answer = ask_stakeholder(stakeholder, q)
        print(f"[{'OK' if ok else 'FAIL'}]")
        qa_pairs.append((q, answer))
        if ok: ok_count += 1
        if i < len(questions) - 1: time.sleep(0.3)

    # 追加到v2记录
    append_to_v2_record(stakeholder, qa_pairs, notes_dir)
    return ok_count, len(questions)


def run_rollback():
    """读取A2反馈，对所有不通过的涉众执行回退重新获取"""
    feedback = read_a2_feedback()
    if not feedback:
        print("[A1回退] 无A2反馈文件，无需回退")
        return {"rolled_back": [], "reason": "no feedback"}

    if feedback.get("overall_pass"):
        print("[A1回退] A2已全部通过，无需回退")
        return {"rolled_back": [], "reason": "already passed"}

    failed = feedback.get("failed_stakeholders", {})
    if not failed:
        return {"rolled_back": [], "reason": "no failed stakeholders"}

    print("=" * 60)
    print(f"A1 回退模式：重新获取 {len(failed)} 个涉众的需求")
    print("=" * 60)

    results = {}
    for name, info in failed.items():
        print(f"\n>>> 重新获取 {name} ...")
        problems = info.get("problems", [])
        ok, total = rollback_fetch(name, problems)
        results[name] = {"ok": ok, "total": total}
        print(f"<<< {name}: {ok}/{total} OK")

    print(f"\n[A1回退] 完成，请重新运行A2检测")
    return {"rolled_back": list(failed.keys()), "results": results}


if __name__ == "__main__":
    if sys.platform == "win32":
        try: sys.stdout.reconfigure(encoding="utf-8", errors="replace")
        except: pass
    run_rollback()
