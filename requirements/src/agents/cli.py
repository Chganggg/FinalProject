"""
 agent_cli.py -- Python CLI 包装器
 Java Spring Boot 通过 subprocess 调用此脚本，执行 CrewAI Agent 任务

 用法:
   python src/agents/cli.py run_a1 <stakeholder>
   python src/agents/cli.py run_stage <A2|A3|A4|A5|A6>
   python src/agents/cli.py chat_ask <stakeholder> <question>
   python src/agents/cli.py generate_questions <stakeholder>
   python src/agents/cli.py rollback_a1 <stakeholder>
   python src/agents/cli.py chat_info <stakeholder>
   python src/agents/cli.py reset_feedback

 输出约定:
   stdout: 最终结果JSON（单行）
   stderr: 逐行日志（Java实时捕获）
"""
import sys, os, json, io

# 编码修复
if sys.platform == "win32":
    try:
        sys.stdout.reconfigure(encoding='utf-8', errors='replace')
        sys.stderr.reconfigure(encoding='utf-8', errors='replace')
    except Exception:
        pass

PROJECT_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, PROJECT_ROOT)
import src.bootstrap  # 自动加载 .env（DEEPSEEK_API_KEY 等），无需硬编码

STAKEHOLDERS = ['库管', '业务员', '采购', '财务', '老板']
STAGE_MODULES = {
    'A2': 'src.agents.crewai_agent_a2',
    'A3': 'src.agents.crewai_agent_a3',
    'A4': 'src.agents.crewai_agent_a4',
    'A5': 'src.agents.crewai_agent_a5',
    'A6': 'src.agents.crewai_agent_a6',
}
A1_MODULES = {n: f'src.agents.crewai_agent_{n}' for n in STAKEHOLDERS}


def log(msg):
    """日志输出到stderr（Java实时捕获）"""
    print(msg, file=sys.stderr, flush=True)


def output(data):
    """结果输出到stdout（Java最终读取）"""
    print(json.dumps(data, ensure_ascii=False), flush=True)


def cmd_run_a1(stakeholder):
    """运行A1涉众访谈"""
    if stakeholder not in A1_MODULES:
        output({"error": f"Unknown stakeholder: {stakeholder}"})
        return
    log(f"[CLI] 开始A1访谈: {stakeholder}")
    mod = __import__(A1_MODULES[stakeholder].replace('-', '_'), fromlist=['generate_questions', 'ask_stakeholder', 'run'])

    # 捕获run()内部的print输出为日志
    old_stdout = sys.stdout
    sys.stdout = log_stream = io.StringIO()

    try:
        results = mod.run()
        captured = log_stream.getvalue()
        for line in captured.split('\n'):
            if line.strip():
                log(line.strip()[:200])
    finally:
        sys.stdout = old_stdout

    output({"success": True, "stakeholder": stakeholder, "message": f"{stakeholder} A1完成"})


def cmd_run_stage(stage):
    """运行A2-A6"""
    if stage not in STAGE_MODULES:
        output({"error": f"Unknown stage: {stage}"})
        return
    log(f"[CLI] 开始{stage}")
    mod = __import__(STAGE_MODULES[stage].replace('-', '_'), fromlist=['run'])

    old_stdout = sys.stdout
    sys.stdout = log_stream = io.StringIO()
    try:
        result = mod.run()
        captured = log_stream.getvalue()
        for line in captured.split('\n'):
            if line.strip():
                log(line.strip()[:200])
    finally:
        sys.stdout = old_stdout

    # 序列化result（可能含不可序列化的内容）
    try:
        json.dumps(result, ensure_ascii=False)
        output({"success": True, "stage": stage, "result": result})
    except (TypeError, ValueError):
        output({"success": True, "stage": stage, "result": str(result)[:3000]})


def cmd_chat_ask(stakeholder, question):
    """单次向涉众提问"""
    if stakeholder not in A1_MODULES:
        output({"error": f"Unknown stakeholder: {stakeholder}"})
        return
    mod_name = A1_MODULES[stakeholder].replace('-', '_')
    # 处理中文模块名
    mod = __import__(mod_name, fromlist=['ask_stakeholder'])
    log(f"[CLI] 向{stakeholder}提问: {question[:60]}...")
    ok, answer = mod.ask_stakeholder(question)
    log(f"[CLI] 回答: {len(answer)} chars, {'OK' if ok else 'FAIL'}")
    output({"success": ok, "question": question, "answer": answer, "stakeholder": stakeholder})


def cmd_generate_questions(stakeholder):
    """DeepSeek生成访谈问题"""
    if stakeholder not in A1_MODULES:
        output({"error": f"Unknown stakeholder: {stakeholder}"})
        return
    mod_name = A1_MODULES[stakeholder].replace('-', '_')
    mod = __import__(mod_name, fromlist=['generate_questions'])
    log(f"[CLI] 为{stakeholder}生成问题...")
    questions = mod.generate_questions()
    log(f"[CLI] 生成{len(questions) if questions else 0}个问题")
    output({"success": bool(questions), "questions": questions or [], "stakeholder": stakeholder})


def cmd_rollback_a1(stakeholder):
    """A2回退：读取A2反馈，追加模式保留历史 + 3次后v4-pro自主决策"""
    if stakeholder not in A1_MODULES:
        output({"error": f"Unknown stakeholder: {stakeholder}"})
        return
    log(f"[CLI] A2回退: 重新获取{stakeholder}需求")
    from src.agents.feedback import read_a2_feedback, read_a5_feedback
    from src.agents.crewai_agent_a1_rollback import generate_refetch_questions, ask_stakeholder

    fb = read_a2_feedback()
    if not fb:
        fb = read_a5_feedback()
    problems = []
    iteration = 1
    if fb:
        iteration = fb.get("iteration", 1)
        if stakeholder in fb.get("failed_stakeholders", {}):
            problems = fb["failed_stakeholders"][stakeholder].get("problems", [])

    notes_dir = os.path.join(PROJECT_ROOT, "knowledge_base", "raw", "notes")
    os.makedirs(notes_dir, exist_ok=True)
    ts = "20260622"
    fp = os.path.join(notes_dir, f"{stakeholder}-{ts}-需求记录-v2.md")

    log(f"[CLI] iteration={iteration}, problems={len(problems)}")

    # ---- 3次后启用 v4-pro 自主决策 ----
    if iteration >= 3:
        log("[CLI] 第3+次回退，启用 deepseek-v4-pro 自主决策...")
        all_records = ""
        if os.path.exists(fp):
            with open(fp, 'r', encoding='utf-8') as f:
                all_records = f.read()

        problems_text = json.dumps(problems, ensure_ascii=False, indent=2)[:4000]
        v4prompt = f"""你是一位资深的农资化肥经销管理系统需求决策专家。

经过{iteration}轮需求获取和质量分析，以下需求问题始终未能解决。现在由你基于所有已有需求记录和领域知识，自主做出最终需求决策。

【检测出的问题】
{problems_text}

【所有累计需求记录】
{all_records[:8000]}

【任务】
请基于以上所有信息，运用你的领域知识，对每个未解决的问题做出最终决策。
决策原则：
1. 优先采用涉众明确表达的量化需求
2. 对于模糊表述，参照农资行业标准实践给出具体数值
3. 对于矛盾需求，以风险控制优先
4. 对于不可行需求，给出可行的替代方案

【输出格式——严格按以下结构】
## 深度思考过程
（对每个问题进行推理分析，说明决策依据）

## v4-pro 最终需求决策
| 序号 | 原问题 | 决策类型 | 最终需求 | 决策理由 |
|------|--------|---------|---------|---------|

## 决策摘要"""
        log("[CLI] 调用 deepseek-v4-pro...")
        import ssl as _ssl
        DEEPSEEK_KEY = os.environ.get("DEEPSEEK_API_KEY", "")
        data = json.dumps({"model":"deepseek-v4-pro","messages":[
            {"role":"system","content":"你是农资化肥经销管理系统需求决策专家。"},
            {"role":"user","content":v4prompt}
        ],"temperature":0.3,"max_tokens":4000}).encode("utf-8")
        req = urllib.request.Request("https://api.deepseek.com/v1/chat/completions",
            data=data, headers={"Content-Type":"application/json","Authorization":"Bearer "+DEEPSEEK_KEY}, method="POST")
        ctx = _ssl.create_default_context()
        with urllib.request.urlopen(req, context=ctx, timeout=120) as resp:
            decision = json.loads(resp.read().decode("utf-8"))["choices"][0]["message"]["content"]
        results = [{"q": f"[v4-pro自主决策·第{iteration}轮] 综合需求决策", "a": decision, "ok": True, "source": "v4-pro-decision"}]
        log(f"[CLI] v4-pro决策完成 ({len(decision)} chars)")
    else:
        # 正常回退模式
        log(f"[CLI] 根据A2的{len(problems)}个问题生成追问...")
        questions = generate_refetch_questions(stakeholder, problems, [])
        if not questions:
            mod_name = A1_MODULES[stakeholder].replace('-', '_')
            mod = __import__(mod_name, fromlist=['generate_questions'])
            questions = mod.generate_questions()

        results = []
        for i, q in enumerate(questions):
            labeled_q = f"[根据A2回退提示·第{iteration}轮] {q}"
            log(f"[CLI] 回退追问{i+1}/{len(questions)}: {q[:50]}...")
            ok, answer = ask_stakeholder(stakeholder, q)
            log(f"  [{'OK' if ok else 'FAIL'}] {len(answer)}chars")
            results.append({"q": labeled_q, "a": answer, "ok": ok, "source": "rollback"})

    # ============ 追加模式：保留所有历史记录 ============
    append_text = f"\n\n## 回退修正·第{iteration}轮（{'v4-pro自主决策' if iteration >= 3 else 'A2反馈后重新获取'}）\n\n"
    append_text += "> 本轮根据质量分析检测出的问题，" + ("由deepseek-v4-pro自主决策最终需求。" if iteration >= 3 else "生成针对性问题重新获取需求。") + "\n\n"
    if iteration < 3:
        append_text += "### 针对性问题\n\n"
        for j, r in enumerate(results):
            append_text += f"{j+1}. {r['q']}\n"
        append_text += "\n### 涉众回答\n\n"
        for j, r in enumerate(results):
            append_text += f"**Q{j+1}：{r['q']}**\n\n{r['a']}\n\n---\n\n"
    else:
        append_text += "### v4-pro 自主决策内容\n\n"
        for r in results:
            append_text += r['a'] + "\n\n---\n\n"

    existing = ""
    if os.path.exists(fp):
        with open(fp, 'r', encoding='utf-8') as f:
            existing = f.read()
    with open(fp, 'w', encoding='utf-8') as f:
        f.write(existing + append_text)

    ok_n = sum(1 for r in results if r['ok'])
    log(f"[CLI] A2回退完成: {ok_n}/{len(results)} OK (追加模式)")
    output({"success": True, "stakeholder": stakeholder, "results": results,
            "ok_count": ok_n, "total": len(results)})


def cmd_chat_info(stakeholder):
    """返回分析师信息"""
    if stakeholder not in A1_MODULES:
        output({"error": f"Unknown stakeholder: {stakeholder}"})
        return
    mod_name = A1_MODULES[stakeholder].replace('-', '_')
    mod = __import__(mod_name, fromlist=['ROLE', 'GOAL', 'BACKSTORY'])
    output({
        "stakeholder": stakeholder,
        "role": getattr(mod, 'ROLE', ''),
        "goal": getattr(mod, 'GOAL', ''),
        "backstory": getattr(mod, 'BACKSTORY', ''),
    })


def cmd_reset_feedback():
    """清空反馈文件"""
    from src.agents.feedback import clear_a2_feedback, clear_a5_feedback
    clear_a2_feedback()
    clear_a5_feedback()
    ccb = os.path.join(PROJECT_ROOT, "knowledge_base", "wiki", "feedback", "A5_ccb_status.json")
    if os.path.exists(ccb):
        os.remove(ccb)
    log("[CLI] 反馈缓存已清空")
    output({"success": True, "message": "反馈已清空"})


def main():
    if len(sys.argv) < 2:
        output({"error": "缺少命令参数", "usage": "python agent_cli.py <command> [args...]"})
        return

    cmd = sys.argv[1]
    log(f"[CLI] 收到命令: {cmd} {' '.join(sys.argv[2:])}")

    try:
        if cmd == 'run_a1':
            cmd_run_a1(sys.argv[2])
        elif cmd == 'run_stage':
            cmd_run_stage(sys.argv[2])
        elif cmd == 'chat_ask':
            cmd_chat_ask(sys.argv[2], sys.argv[3])
        elif cmd == 'generate_questions':
            cmd_generate_questions(sys.argv[2])
        elif cmd == 'rollback_a1':
            cmd_rollback_a1(sys.argv[2])
        elif cmd == 'chat_info':
            cmd_chat_info(sys.argv[2])
        elif cmd == 'reset_feedback':
            cmd_reset_feedback()
        else:
            output({"error": f"未知命令: {cmd}"})
    except Exception as e:
        import traceback
        traceback.print_exc(file=sys.stderr)
        output({"error": str(e)})


if __name__ == "__main__":
    main()
