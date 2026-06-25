"""
 CrewAI Web 控制台 -- A1(访谈) + A2(质量分析) + A3(建模) + A4(SRS)
 访问: http://127.0.0.1:5002
"""
import sys, os, threading, json, time
from datetime import datetime

PROJECT_ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
KB_ROOT = os.path.join(PROJECT_ROOT, "knowledge_base")
sys.path.insert(0, PROJECT_ROOT)
import src.bootstrap  # 自动加载 .env（DEEPSEEK_API_KEY 等），无需硬编码

from flask import Flask, render_template, jsonify, request
import json as _json
app = Flask(__name__, template_folder='templates')

# ============================================================
# Agent 注册表 -- A1×5 + A2 + A3 + A4
# ============================================================
A1_AGENTS = {
    "库管":   {"title":"仓库管理领域需求分析师","target":"库管（仓库管理员）","icon":"库","color":"#2c5282","stage":"A1","mod":"src.agents.crewai_agent_库管"},
    "业务员": {"title":"销售业务领域需求分析师","target":"业务员（销售专员）","icon":"业","color":"#c53030","stage":"A1","mod":"src.agents.crewai_agent_业务员"},
    "采购":   {"title":"采购供应链领域需求分析师","target":"采购（采购专员）","icon":"采","color":"#2b6cb0","stage":"A1","mod":"src.agents.crewai_agent_采购"},
    "财务":   {"title":"财务系统领域需求分析师","target":"财务（财务专员）","icon":"财","color":"#2f855a","stage":"A1","mod":"src.agents.crewai_agent_财务"},
    "老板":   {"title":"企业经营领域需求分析师","target":"老板（企业所有者）","icon":"老","color":"#6b46c1","stage":"A1","mod":"src.agents.crewai_agent_老板"},
}

STAGE_AGENTS = {
    "A2": {"title":"需求质量分析智能体","target":"六维检测+判断分支","icon":"A2","color":"#e53e3e","stage":"A2","mod":"src.agents.crewai_agent_a2"},
    "A3": {"title":"建模智能体","target":"UML用例图/活动图/时序图","icon":"A3","color":"#dd6b20","stage":"A3","mod":"src.agents.crewai_agent_a3"},
    "A4": {"title":"需求文档智能体","target":"IEEE 830 SRS生成","icon":"A4","color":"#6b46c1","stage":"A4","mod":"src.agents.crewai_agent_a4"},
    "A5": {"title":"需求验证智能体","target":"交叉验证四类材料","icon":"A5","color":"#0891b2","stage":"A5","mod":"src.agents.crewai_agent_a5"},
    "A6": {"title":"需求基线智能体","target":"CCB通过后创立正式基线+RTM","icon":"A6","color":"#16a34a","stage":"A6","mod":"src.agents.crewai_agent_a6"},
}

ALL_AGENTS = {**A1_AGENTS, **STAGE_AGENTS}

# Pre-serialize for safe template injection
A1_JSON = _json.dumps(A1_AGENTS, ensure_ascii=False)
STAGES_JSON = _json.dumps(STAGE_AGENTS, ensure_ascii=False)

_task_status = {}
_task_results = {}
_task_logs = {}
_task_lock = threading.Lock()

for n in ALL_AGENTS:
    _task_status[n] = "idle"
    _task_results[n] = []
    _task_logs[n] = []

def log(name, msg):
    with _task_lock:
        _task_logs[name].append(f"[{datetime.now().strftime('%H:%M:%S')}] {msg}")

def run_a1(name):
    """A1: 涉众访谈"""
    meta = A1_AGENTS[name]
    mod = __import__(meta['mod'], fromlist=['generate_questions','ask_stakeholder'])
    notes_dir = os.path.join(KB_ROOT,"raw","notes")
    os.makedirs(notes_dir, exist_ok=True)

    log(name, f"加载 {meta['title']} ...")
    log(name, "Step 1: DeepSeek 生成访谈问题...")
    questions = mod.generate_questions()
    if not questions:
        log(name, "ERROR: 问题生成失败")
        with _task_lock: _task_status[name] = "error"
        return

    log(name, f"已生成 {len(questions)} 个问题")
    results = []
    for i, q in enumerate(questions):
        log(name, f"Q{i+1}/{len(questions)}: {q[:60]}...")
        ok, answer = mod.ask_stakeholder(q)
        log(name, f"  [{'OK' if ok else 'FAIL'}] {len(answer)}chars")
        results.append({"q":q,"a":answer,"ok":ok})
        with _task_lock: _task_results[name] = list(results)
        if i < len(questions)-1: time.sleep(0.3)

    # Save v2
    ts = "20260622"
    fp = os.path.join(notes_dir, f"{name}-{ts}-需求记录-v2.md")
    lines = [f"# {name} -- v2需求记录","","## 访谈者",f"- {meta['title']}","","## 问题",""]
    for j,q in enumerate(questions): lines.append(f"{j+1}. {q}")
    lines += ["","## 回答",""]
    for j,r in enumerate(results):
        lines += [f"### Q{j+1}: {r['q']}","",r['a'],"","---",""]
    with open(fp,'w',encoding='utf-8') as f: f.write('\n'.join(lines))

    ok_n = sum(1 for r in results if r['ok'])
    log(name, f"完成: {ok_n}/{len(results)} OK -> {os.path.basename(fp)}")
    with _task_lock: _task_status[name] = "done"; _task_results[name] = results

def run_stage(name):
    """A2/A3/A4/A5/A6: 调用 mod.run()"""
    meta = STAGE_AGENTS[name]
    mod = __import__(meta['mod'], fromlist=['run'])

    # Capture print output as logs
    import io
    old_stdout = sys.stdout
    sys.stdout = buf = io.StringIO()

    try:
        with _task_lock: _task_status[name] = "running"
        log(name, f"启动 {meta['title']} ...")
        result = mod.run()
        # Read captured output
        output = buf.getvalue()
        for line in output.split('\n'):
            if line.strip():
                log(name, line.strip()[:200])
        if result:
            with _task_lock:
                _task_status[name] = "done"
                # A2: 存结构化回退信息（含需重跑的A1涉众 + 完整问题详情）
                if name == "A2" and isinstance(result, dict):
                    failed = result.get("failed", {})
                    passed = result.get("passed", [])
                    overall = result.get("overall_pass", False)
                    fail_detail = {}
                    for fn, finfo in failed.items():
                        probs = finfo.get("problems", []) if isinstance(finfo, dict) else []
                        # 截断每个问题的source_text避免过大
                        clean_probs = []
                        for p in probs:
                            if isinstance(p, dict):
                                clean_probs.append({
                                    "type": p.get("type","?"),
                                    "severity": p.get("severity","?"),
                                    "description": (p.get("description","")[:150]),
                                    "source_text": (p.get("source_text","")[:100]),
                                    "suggestion": (p.get("suggestion","")[:120]),
                                })
                        fail_detail[fn] = {
                            "count": len(clean_probs),
                            "types": list(set(p.get("type","?") for p in clean_probs)),
                            "problems": clean_probs,
                        }
                    _task_results[name] = [{
                        "output": ("全部通过，可进入A3建模" if overall
                                   else "不通过，需回退A1重新获取以下涉众需求: " + ", ".join(failed.keys())),
                        "overall_pass": overall,
                        "failed_stakeholders": list(failed.keys()),
                        "passed_stakeholders": passed,
                        "failed_detail": fail_detail,
                        "needs_rollback": not overall and len(failed) > 0,
                    }]
                # A3: store ONLY this run's diagrams (not old files)
                elif name == "A3" and isinstance(result, dict) and "diagrams" in result:
                    svgs = result.get("svgs", [])
                    _task_results[name] = [{
                        "name": s.get("name",""),
                        "file": s.get("file",""),
                        "svg_url": f"/api/uml-svg/{s.get('file','')}",
                        "puml_url": f"/api/uml-puml/{s.get('file','')}"
                    } for s in svgs]
                # A6: blocked by CCB
                elif name == "A6" and isinstance(result, dict) and result.get("status") == "blocked":
                    _task_results[name] = [{"output": f"CCB未通过: {result.get('reason','')}"}]
                    log(name, f"BLOCKED: {result.get('reason','')}")
                # A6: success
                elif name == "A6" and isinstance(result, dict) and result.get("status") == "done":
                    _task_results[name] = [{"output": f"基线创立成功: {result.get('baseline','')}\n产物: {', '.join(result.get('copied',[]))}"}]
                # A5: awaiting CCB
                elif name == "A5" and isinstance(result, dict):
                    _task_results[name] = [{"output": "验证完成，等待CCB确认（请在A5卡片下方点击通过/退回）", "awaiting_ccb": True}]
                else:
                    _task_results[name] = [{"output": str(result)[:2000]}]
        else:
            with _task_lock: _task_status[name] = "done"
        log(name, f"{meta['title']} 完成")
    except Exception as e:
        log(name, f"ERROR: {str(e)}")
        with _task_lock: _task_status[name] = "error"
    finally:
        sys.stdout = old_stdout

# ============================================================
# Routes
# ============================================================
@app.route("/")
def index():
    return render_template("index.html", a1_json=A1_JSON, stages_json=STAGES_JSON)

# ============================================================
# A1 专属聊天界面（每个 Agent 一个，分析师 + 涉众双面板）
# ============================================================
@app.route("/chat/<name>")
def chat_page(name):
    if name not in A1_AGENTS:
        return "Agent not found", 404
    meta = A1_AGENTS[name]
    # 加载该 agent 的 Role/Goal/Backstory
    try:
        mod = __import__(meta['mod'], fromlist=['ROLE','GOAL','BACKSTORY'])
        role = getattr(mod, 'ROLE', '')
        goal = getattr(mod, 'GOAL', '')
        backstory = getattr(mod, 'BACKSTORY', '')
    except Exception:
        role = goal = backstory = ''
    return render_template("chat.html", name=name, meta=meta,
                           role=role, goal=goal, backstory=backstory)

@app.route("/api/chat-info/<name>")
def chat_info(name):
    """返回该 Agent 的分析师信息"""
    if name not in A1_AGENTS:
        return jsonify({"error":"not found"}), 404
    meta = A1_AGENTS[name]
    try:
        mod = __import__(meta['mod'], fromlist=['ROLE','GOAL','BACKSTORY'])
        return jsonify({
            "name": name, "meta": meta,
            "analyst": {
                "title": meta['title'],
                "role": getattr(mod,'ROLE',''),
                "goal": getattr(mod,'GOAL',''),
                "backstory": getattr(mod,'BACKSTORY',''),
            },
            "stakeholder": {
                "name": name,
                "role": meta['target'],
                "platform": "https://210.34.148.101:5000/project/04",
            }
        })
    except Exception as e:
        return jsonify({"error": str(e)}), 500

@app.route("/api/chat-ask/<name>", methods=["POST"])
def chat_ask(name):
    """分析师向涉众提问（用户手输问题）—— 同步追加到主页结果"""
    if name not in A1_AGENTS:
        return jsonify({"error":"not found"}), 404
    data = request.get_json()
    question = data.get("question","").strip()
    if not question:
        return jsonify({"error":"问题不能为空"}), 400
    try:
        mod = __import__(A1_AGENTS[name]['mod'], fromlist=['ask_stakeholder'])
        ok, answer = mod.ask_stakeholder(question)
        # 同步追加到 _task_results，使主页「结果」区可见
        with _task_lock:
            existing = list(_task_results.get(name, []))
            existing.append({"q": question, "a": answer, "ok": ok, "source": "chat"})
            _task_results[name] = existing
            if _task_status.get(name) == "idle":
                _task_status[name] = "done"  # 标记为有结果
        return jsonify({"question":question,"answer":answer,"success":ok})
    except Exception as e:
        return jsonify({"error": str(e)}), 500

@app.route("/api/chat-auto/<name>", methods=["POST"])
def chat_auto(name):
    """分析师自动生成问题并向涉众提问（AI驱动访谈）"""
    if name not in A1_AGENTS:
        return jsonify({"error":"not found"}), 404
    try:
        mod = __import__(A1_AGENTS[name]['mod'], fromlist=['generate_questions','ask_stakeholder'])
        questions = mod.generate_questions()
        if not questions:
            return jsonify({"error":"问题生成失败"}), 500
        # 取第一个问题提问
        q = questions[0]
        ok, answer = mod.ask_stakeholder(q)
        return jsonify({
            "all_questions": questions,
            "question": q,
            "answer": answer,
            "success": ok
        })
    except Exception as e:
        return jsonify({"error": str(e)}), 500

@app.route("/api/chat-history/<name>")
def chat_history(name):
    """读取该涉众v2需求记录的历史Q&A（供聊天页加载历史记录）"""
    if name not in A1_AGENTS:
        return jsonify({"error":"not found"}), 404
    fp = os.path.join(KB_ROOT, "raw", "notes", f"{name}-20260622-需求记录-v2.md")
    qa_list = []
    if os.path.exists(fp):
        import re as _re
        with open(fp, 'r', encoding='utf-8') as f:
            content = f.read()
        # 解析 ### Q1: 问题 / ### 追问Q1: 问题 格式
        blocks = _re.split(r'\n###\s*(?:追问)?Q\d+[:：]\s*', content)
        for i in range(1, len(blocks)):
            block = blocks[i].strip()
            if not block:
                continue
            # 第一行是问题（如果split带上了），但split后block开头是问题文本
            # 实际：### Q1: 问题内容\n\n回答 -> split后 block = "问题内容\n\n回答..."
            parts = block.split('\n\n', 1)
            q_text = parts[0].strip()
            a_text = parts[1].strip() if len(parts) > 1 else ''
            # 去掉末尾的 ---
            a_text = _re.sub(r'\n---\s*$', '', a_text).strip()
            if q_text and a_text:
                qa_list.append({"q": q_text, "a": a_text})
    return jsonify({"name": name, "history": qa_list, "count": len(qa_list)})

@app.route("/api/agents")
def api_agents():
    r = {}
    for n, m in ALL_AGENTS.items():
        r[n] = {**m, "status":_task_status.get(n,"idle"),
                "results_count":len(_task_results.get(n,[])),
                "ok_count":sum(1 for x in _task_results.get(n,[]) if x.get('ok')),
                "logs":_task_logs.get(n,[])}
    return jsonify(r)

@app.route("/api/run/<name>", methods=["POST"])
def api_run(name):
    if name not in ALL_AGENTS:
        return jsonify({"error":"Unknown"}), 404
    if _task_status.get(name) == "running":
        return jsonify({"error":"Already running"}), 409

    if name in A1_AGENTS:
        target = lambda: run_a1(name)
    else:
        target = lambda: run_stage(name)

    t = threading.Thread(target=target, daemon=True)
    t.start()
    return jsonify({"message":f"{name} started"})

@app.route("/api/rollback-a1/<name>", methods=["POST"])
def api_rollback_a1(name):
    """A2回退触发：清空指定A1的旧结果，标记为回退重运行"""
    if name not in A1_AGENTS:
        return jsonify({"error":"Unknown"}), 404
    with _task_lock:
        _task_results[name] = []
        _task_logs[name] = [f"[A2回退触发] 因A2检测出需求问题，重新获取{A1_AGENTS[name]['target']}的需求"]
        _task_status[name] = "idle"  # 置为idle待运行
    # 也清空A2状态（因为重新获取后需要重跑A2）
    if _task_status.get("A2") == "done":
        with _task_lock:
            _task_status["A2"] = "idle"
            _task_results["A2"] = []
    return jsonify({"message": f"{name} 已标记为A2回退重运行"})

@app.route("/api/run-rollback-a1/<name>", methods=["POST"])
def api_run_rollback_a1(name):
    """A2回退专用A1运行：读取A2反馈，生成针对性问题重新获取需求"""
    if name not in A1_AGENTS:
        return jsonify({"error":"Unknown"}), 404
    if _task_status.get(name) == "running":
        return jsonify({"error":"Already running"}), 409

    def run_rollback_a1_thread():
        global _task_status, _task_results, _task_logs
        meta = A1_AGENTS[name]
        with _task_lock:
            _task_status[name] = "running"
            _task_results[name] = []
            _task_logs[name] = [f"[A2回退] 读取A2反馈，生成针对性问题重新访谈{name}..."]

        def log(msg):
            with _task_lock:
                _task_logs[name].append(f"[{datetime.now().strftime('%H:%M:%S')}] {msg}")

        try:
            # 读取A2反馈（含迭代次数）
            from src.agents.feedback import read_a2_feedback, read_a5_feedback
            fb = read_a2_feedback()
            if not fb:
                fb = read_a5_feedback()
            problems = []
            iteration = 1
            if fb:
                iteration = fb.get("iteration", 1)
                if name in fb.get("failed_stakeholders", {}):
                    problems = fb["failed_stakeholders"][name].get("problems", [])

            notes_dir = os.path.join(KB_ROOT, "raw", "notes")
            os.makedirs(notes_dir, exist_ok=True)
            ts = "20260622"
            fp = os.path.join(notes_dir, f"{name}-{ts}-需求记录-v2.md")

            log(f"[A2回退] iteration={iteration}, problems={len(problems)}")

            # ---- 核心逻辑：3次后启用 v4-pro 自主决策 ----
            DEEPSEEK_KEY = os.environ.get("DEEPSEEK_API_KEY", "")
            if iteration >= 3:
                log("[A2回退] 第3+次回退，启用 deepseek-v4-pro 自主决策模式...")
                results = []
                with _task_lock:
                    _task_results[name] = results

                # 读取全部累计需求记录
                all_records = ""
                if os.path.exists(fp):
                    with open(fp, 'r', encoding='utf-8') as f:
                        all_records = f.read()

                # 构建 v4-pro 自主决策 prompt
                problems_text = json.dumps(problems, ensure_ascii=False, indent=2)[:4000]
                v4prompt = f"""你是一位资深的农资化肥经销管理系统需求决策专家。

【背景】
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
3. 对于矛盾需求，以风险控制优先（老板＞财务＞库管＞业务员＞采购）
4. 对于不可行需求，给出可行的替代方案

【输出格式——严格按以下结构】
## 深度思考过程
（对每个问题进行推理分析，说明决策依据）

## v4-pro 最终需求决策
| 序号 | 原问题 | 决策类型 | 最终需求 | 决策理由 |
|------|--------|---------|---------|---------|
| 1 | | 量化/替代/采纳/否决 | | |

## 决策摘要
简要总结本次自主决策的结果。"""
                log("[A2回退] 调用 deepseek-v4-pro 自主决策...")
                import ssl as _ssl
                data = json.dumps({"model":"deepseek-v4-pro","messages":[
                    {"role":"system","content":"你是农资化肥经销管理系统需求决策专家，擅长在需求模糊/矛盾时做出专业判断。"},
                    {"role":"user","content":v4prompt}
                ],"temperature":0.3,"max_tokens":4000}).encode("utf-8")
                req = urllib.request.Request("https://api.deepseek.com/v1/chat/completions",
                    data=data, headers={"Content-Type":"application/json","Authorization":"Bearer "+DEEPSEEK_KEY}, method="POST")
                ctx = _ssl.create_default_context()
                with urllib.request.urlopen(req, context=ctx, timeout=120) as resp:
                    v4result = json.loads(resp.read().decode("utf-8"))
                    decision = v4result["choices"][0]["message"]["content"]
                results.append({"q": f"[v4-pro自主决策·第{iteration}轮] 综合需求决策", "a": decision, "ok": True, "source": "v4-pro-decision"})
                with _task_lock:
                    _task_results[name] = list(results)
                log(f"[A2回退] v4-pro决策完成 ({len(decision)} chars)")
            else:
                # ---- 正常回退模式（第1-2次）----
                from src.agents.crewai_agent_a1_rollback import generate_refetch_questions, ask_stakeholder
                log(f"[A2回退] 根据A2检测出的{len(problems)}个问题，生成针对性追问...")
                questions = generate_refetch_questions(name, problems, [])
                if not questions:
                    log("[A2回退] 无法生成追问，使用常规问题")
                    mod = __import__(meta['mod'], fromlist=['generate_questions'])
                    questions = mod.generate_questions()

                results = []
                for i, q in enumerate(questions):
                    labeled_q = f"[根据A2回退提示·第{iteration}轮] {q}"
                    log(f"  回退追问{i+1}/{len(questions)}: {q[:50]}...")
                    ok, answer = ask_stakeholder(name, q)
                    log(f"    [{'OK' if ok else 'FAIL'}] {len(answer)}chars")
                    results.append({"q": labeled_q, "a": answer, "ok": ok, "source": "rollback"})
                    with _task_lock:
                        _task_results[name] = list(results)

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

            # 追加到已有文件（保留所有历史）
            existing = ""
            if os.path.exists(fp):
                with open(fp, 'r', encoding='utf-8') as f:
                    existing = f.read()
            with open(fp, 'w', encoding='utf-8') as f:
                f.write(existing + append_text)

            ok_n = sum(1 for r in results if r['ok'])
            log(f"[A2回退] 完成: {ok_n}/{len(results)} OK -> {os.path.basename(fp)}")
            with _task_lock:
                _task_status[name] = "done"
                _task_results[name] = results
        except Exception as e:
            log(f"ERROR: {str(e)}")
            import traceback
            traceback.print_exc(file=sys.stderr)
            with _task_lock:
                _task_status[name] = "error"

    t = threading.Thread(target=run_rollback_a1_thread, daemon=True)
    t.start()
    return jsonify({"message": f"{name} A2回退重运行已启动"})

@app.route("/api/run-stage/<stage>", methods=["POST"])
def api_run_stage(stage):
    """Run a stage (A2/A3/A4)"""
    if stage not in STAGE_AGENTS:
        return jsonify({"error":"Unknown stage"}), 404
    if _task_status.get(stage) == "running":
        return jsonify({"error":"Already running"}), 409
    t = threading.Thread(target=lambda: run_stage(stage), daemon=True)
    t.start()
    return jsonify({"message":f"{stage} started"})

@app.route("/api/run-all-a1", methods=["POST"])
def api_run_all_a1():
    for n in A1_AGENTS:
        if _task_status.get(n) == "running":
            return jsonify({"error":f"{n} is running"}), 409
    def concurrent():
        """并发运行全部A1——5个涉众同时访谈"""
        threads = []
        for n in A1_AGENTS:
            t = threading.Thread(target=run_a1, args=(n,), daemon=True)
            t.start()
            threads.append(t)
        for t in threads:
            t.join()
    threading.Thread(target=concurrent, daemon=True).start()
    return jsonify({"message":"All A1 started concurrently"})

@app.route("/api/results/<name>")
def api_results(name):
    if name not in ALL_AGENTS:
        return jsonify({"error":"Unknown"}), 404
    return jsonify({"name":name,"status":_task_status.get(name,"idle"),
                    "results":_task_results.get(name,[]),"logs":_task_logs.get(name,[])})

@app.route("/api/reset", methods=["POST"])
def api_reset():
    for n in ALL_AGENTS:
        _task_status[n] = "idle"
        _task_results[n] = []
        _task_logs[n] = []
    return jsonify({"message":"Reset"})

# ============================================================
# UML 文件服务（A3 产物）
# ============================================================
@app.route("/api/uml-svg/<path:fname>")
def api_uml_svg(fname):
    """返回 UML SVG 图片"""
    summaries_dir = os.path.join(KB_ROOT, "wiki", "summaries")
    fp = os.path.join(summaries_dir, f"{fname}.svg")
    if os.path.exists(fp):
        with open(fp, 'r', encoding='utf-8') as f:
            return f.read(), 200, {'Content-Type': 'image/svg+xml; charset=utf-8'}
    return "SVG not found", 404

@app.route("/api/uml-puml/<path:fname>")
def api_uml_puml(fname):
    """返回 PlantUML 源码"""
    summaries_dir = os.path.join(KB_ROOT, "wiki", "summaries")
    fp = os.path.join(summaries_dir, f"{fname}.puml")
    if os.path.exists(fp):
        with open(fp, 'r', encoding='utf-8') as f:
            content = f.read()
        return jsonify({"file": fname, "code": content})
    return jsonify({"error":"not found"}), 404

@app.route("/api/uml-list")
def api_uml_list():
    """列出所有已生成的 UML 图"""
    summaries_dir = os.path.join(KB_ROOT, "wiki", "summaries")
    diagrams = []
    if os.path.exists(summaries_dir):
        for fn in sorted(os.listdir(summaries_dir)):
            if fn.endswith('.puml'):
                base = fn[:-5]
                has_svg = os.path.exists(os.path.join(summaries_dir, f"{base}.svg"))
                diagrams.append({
                    "file": base,
                    "name": base.replace("UML_",""),
                    "svg_url": f"/api/uml-svg/{base}" if has_svg else None,
                    "puml_url": f"/api/uml-puml/{base}"
                })
    return jsonify({"diagrams": diagrams})

# ============================================================
# CCB 人工确认（阶段三子阶段2）
# ============================================================
@app.route("/api/ccb-status")
def api_ccb_status():
    """获取 CCB 确认状态"""
    ccb_path = os.path.join(KB_ROOT, "wiki", "feedback", "A5_ccb_status.json")
    if os.path.exists(ccb_path):
        with open(ccb_path, 'r', encoding='utf-8') as f:
            return jsonify(json.load(f))
    return jsonify({"verified": False, "awaiting_ccb": False, "ccb_decision": None})

@app.route("/api/a5-result")
def api_a5_result():
    """获取A5验证结果（判断CCB面板是否该显示）"""
    from src.agents.feedback import read_a5_feedback
    fb = read_a5_feedback()
    if fb is None:
        return jsonify({"overall_pass": None, "message": "A5尚未运行"})
    return jsonify({
        "overall_pass": fb.get("overall_pass"),
        "problem_type": fb.get("problem_type"),
        "target_stage": fb.get("target_stage"),
        "iteration": fb.get("iteration"),
    })

@app.route("/api/ccb-decide", methods=["POST"])
def api_ccb_decide():
    """CCB 人工确认决策
    decision: approved(通过) / reject_acquisition(退回获取) / reject_analysis(退回分析)
    """
    data = request.get_json()
    decision = data.get("decision")
    reason = data.get("reason", "")
    if decision not in ["approved", "reject_acquisition", "reject_analysis"]:
        return jsonify({"error": "Invalid decision"}), 400

    ccb_path = os.path.join(KB_ROOT, "wiki", "feedback", "A5_ccb_status.json")
    status = {"verified": True, "awaiting_ccb": False, "ccb_decision": decision,
              "reason": reason, "decided_at": time.strftime('%Y-%m-%d %H:%M:%S')}
    with open(ccb_path, 'w', encoding='utf-8') as f:
        json.dump(status, f, ensure_ascii=False, indent=2)

    flow = {"approved":"-> 进入阶段四(A6基线创立)",
            "reject_acquisition":"-> 退回需求获取(A1)",
            "reject_analysis":"-> 退回需求分析(A2-A4)"}
    return jsonify({"message": f"CCB决策: {decision} {flow[decision]}", "status": status})

if __name__ == "__main__":
    if sys.platform == 'win32':
        try: sys.stdout.reconfigure(encoding='utf-8',errors='replace')
        except: pass
    print("="*60)
    print("  CrewAI Web 控制台 -- A1/A2/A3/A4")
    print("  http://127.0.0.1:5002")
    print("="*60)
    app.run(host="127.0.0.1", port=5002, debug=True)
