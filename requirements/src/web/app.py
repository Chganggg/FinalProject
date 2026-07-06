"""
 CrewAI Web 控制台 — A1(访谈) + A2(质量分析) + A3(建模) + A4(SRS) + A5(验证) + A6(基线)
 访问: http://127.0.0.1:5002

 v3.1 更新: A1精简全面访谈 (2轮 × 5-6题 = 10-12题/涉众, 每题覆盖完整功能模块)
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
# Agent 注册表 — A1×5 + A2 + A3 + A4 + A5 + A6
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

A1_JSON = _json.dumps(A1_AGENTS, ensure_ascii=False)
STAGES_JSON = _json.dumps(STAGE_AGENTS, ensure_ascii=False)

_task_status = {}
_task_results = {}
_task_logs = {}
_task_rounds = {}  # {name: {current_round, total_rounds, rounds_data: {1: {name,qa_count,ok_count}}}}
_task_lock = threading.Lock()

for n in ALL_AGENTS:
    _task_status[n] = "idle"
    _task_results[n] = []
    _task_logs[n] = []
    _task_rounds[n] = {"current": 0, "total": 2, "rounds_data": {}}

def log(name, msg):
    with _task_lock:
        _task_logs[name].append(f"[{datetime.now().strftime('%H:%M:%S')}] {msg}")

# ============================================================
# A1 多轮访谈 (v3)
# ============================================================
def run_a1(name, max_rounds=2):
    """A1: 精简全面访谈 (2 rounds × 5-6 comprehensive questions)"""
    meta = A1_AGENTS[name]
    mod = __import__(meta['mod'], fromlist=['ROLE','GOAL','BACKSTORY','COVERAGE_AREAS','PRIORITY_AREAS'])
    notes_dir = os.path.join(KB_ROOT, "raw", "notes")
    os.makedirs(notes_dir, exist_ok=True)

    # 初始化
    from src.agents.a1_interview_engine import InterviewEngine, StakeholderConfig
    cfg = StakeholderConfig(
        name, getattr(mod, 'ROLE', ''),
        getattr(mod, 'GOAL', ''),
        getattr(mod, 'BACKSTORY', ''),
        getattr(mod, 'COVERAGE_AREAS', []),
        getattr(mod, 'PRIORITY_AREAS', []),
    )
    engine = InterviewEngine(cfg, notes_dir=notes_dir)

    log(name, f"启动多轮访谈引擎 (v3): {len(cfg.coverage_areas)}个覆盖领域, {max_rounds}轮")
    with _task_lock:
        _task_rounds[name] = {"current": 0, "total": max_rounds, "rounds_data": {}}

    round_names = {1: "模块化全面访谈", 2: "异常边界+深挖补缺"}

    def round_callback(round_num, round_name, results):
        ok_n = sum(1 for r in results if r['ok'])
        with _task_lock:
            _task_rounds[name]["current"] = round_num
            _task_rounds[name]["rounds_data"][round_num] = {
                "name": round_name, "qa_count": len(results), "ok_count": ok_n
            }
            # 追加结果到 _task_results（供前端展示）
            existing = list(_task_results.get(name, []))
            for r in results:
                existing.append({
                    "q": r['q'], "a": r['a'], "ok": r['ok'],
                    "round": round_num, "round_name": round_name
                })
            _task_results[name] = existing

    # 执行多轮访谈
    try:
        result = engine.run(max_rounds=max_rounds, callback=round_callback)
    except Exception as e:
        log(name, f"ERROR: {str(e)}")
        import traceback
        traceback.print_exc()
        with _task_lock:
            _task_status[name] = "error"
        return

    with _task_lock:
        _task_status[name] = "done"
        _task_results[name] = result.get("all_qa", [])

    ok_n = result.get("ok_count", 0)
    total = result.get("total_qa", 0)
    cov = result.get("coverage_report", {})
    log(name, f"完成: {result['total_rounds']}轮/{total}题/{ok_n}OK (覆盖率{cov.get('coverage_rate','?')})")
    log(name, f"覆盖: {len(cov.get('covered',[]))}/{cov.get('total_areas',0)} 领域, 未覆盖: {cov.get('uncovered',[])}")

# ============================================================
# A1 单轮运行 (供手动控制)
# ============================================================
def run_a1_single_round(name, round_num):
    """运行A1的指定轮次"""
    meta = A1_AGENTS[name]
    mod = __import__(meta['mod'], fromlist=['ROLE','GOAL','BACKSTORY','COVERAGE_AREAS','PRIORITY_AREAS'])
    notes_dir = os.path.join(KB_ROOT, "raw", "notes")
    os.makedirs(notes_dir, exist_ok=True)

    from src.agents.a1_interview_engine import InterviewEngine, StakeholderConfig
    cfg = StakeholderConfig(
        name, getattr(mod, 'ROLE', ''),
        getattr(mod, 'GOAL', ''),
        getattr(mod, 'BACKSTORY', ''),
        getattr(mod, 'COVERAGE_AREAS', []),
        getattr(mod, 'PRIORITY_AREAS', []),
    )
    engine = InterviewEngine(cfg, notes_dir=notes_dir)

    # 加载已有QA
    with _task_lock:
        existing = _task_results.get(name, [])
    engine.all_qa = list(existing)

    log(name, f"第{round_num}轮问题生成中...")
    round_result = engine.run_single_round(round_num)

    if "error" in round_result:
        log(name, f"ERROR: {round_result['error']}")
        return

    ok_n = round_result.get("ok_count", 0)
    total = round_result.get("total", 0)
    log(name, f"第{round_num}轮完成: {ok_n}/{total} OK")

    with _task_lock:
        _task_results[name] = engine.all_qa
        _task_rounds[name]["current"] = round_num
        _task_rounds[name]["rounds_data"][round_num] = {
            "name": round_result["name"], "qa_count": total, "ok_count": ok_n
        }
        _task_status[name] = "done"

def run_stage(name):
    """A2/A3/A4/A5/A6: 调用 mod.run()"""
    meta = STAGE_AGENTS[name]
    mod = __import__(meta['mod'], fromlist=['run'])

    import io
    old_stdout = sys.stdout
    sys.stdout = buf = io.StringIO()

    try:
        with _task_lock: _task_status[name] = "running"
        log(name, f"启动 {meta['title']} ...")
        result = mod.run()
        output = buf.getvalue()
        for line in output.split('\n'):
            if line.strip():
                log(name, line.strip()[:200])
        if result:
            with _task_lock: _task_status[name] = "done"
            if name == "A2" and isinstance(result, dict):
                failed = result.get("failed", {})
                passed = result.get("passed", [])
                overall = result.get("overall_pass", False)
                fail_detail = {}
                for fn, finfo in failed.items():
                    probs = finfo.get("problems", []) if isinstance(finfo, dict) else []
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
            elif name == "A3" and isinstance(result, dict) and "diagrams" in result:
                svgs = result.get("svgs", [])
                _task_results[name] = [{
                    "name": s.get("name",""),
                    "file": s.get("file",""),
                    "svg_url": f"/api/uml-svg/{s.get('file','')}",
                    "puml_url": f"/api/uml-puml/{s.get('file','')}"
                } for s in svgs]
            elif name == "A6" and isinstance(result, dict) and result.get("status") == "blocked":
                _task_results[name] = [{"output": f"CCB未通过: {result.get('reason','')}"}]
                log(name, f"BLOCKED: {result.get('reason','')}")
            elif name == "A6" and isinstance(result, dict) and result.get("status") == "done":
                _task_results[name] = [{"output": f"基线创立成功: {result.get('baseline','')}\n产物: {', '.join(result.get('copied',[]))}"}]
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
# A1 专属聊天界面
# ============================================================
@app.route("/chat/<name>")
def chat_page(name):
    if name not in A1_AGENTS:
        return "Agent not found", 404
    meta = A1_AGENTS[name]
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
    """手动追问"""
    if name not in A1_AGENTS:
        return jsonify({"error":"not found"}), 404
    data = request.get_json()
    question = data.get("question","").strip()
    if not question:
        return jsonify({"error":"问题不能为空"}), 400
    try:
        mod = __import__(A1_AGENTS[name]['mod'], fromlist=['ask_stakeholder'])
        ok, answer = mod.ask_stakeholder(question)
        with _task_lock:
            existing = list(_task_results.get(name, []))
            existing.append({"q": question, "a": answer, "ok": ok, "source": "chat", "round": 0, "round_name": "手动追问"})
            _task_results[name] = existing
            if _task_status.get(name) == "idle":
                _task_status[name] = "done"
        return jsonify({"question":question,"answer":answer,"success":ok})
    except Exception as e:
        return jsonify({"error": str(e)}), 500

@app.route("/api/chat-auto/<name>", methods=["POST"])
def chat_auto(name):
    """AI驱动自动提问（单题）"""
    if name not in A1_AGENTS:
        return jsonify({"error":"not found"}), 404
    try:
        mod = __import__(A1_AGENTS[name]['mod'], fromlist=['generate_questions','ask_stakeholder'])
        questions = mod.generate_questions()
        if not questions:
            return jsonify({"error":"问题生成失败"}), 500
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
    """读取该涉众v3需求记录"""
    if name not in A1_AGENTS:
        return jsonify({"error":"not found"}), 404
    # 优先读取 v3 记录，其次 v2
    import glob as _glob
    notes_dir = os.path.join(KB_ROOT, "raw", "notes")
    patterns = [
        os.path.join(notes_dir, f"{name}-*-需求记录-v3-多轮.md"),
        os.path.join(notes_dir, f"{name}-*-需求记录-v2.md"),
    ]
    qa_list = []
    for pat in patterns:
        files = sorted(_glob.glob(pat), reverse=True)
        if files:
            import re as _re
            with open(files[0], 'r', encoding='utf-8') as f:
                content = f.read()
            blocks = _re.split(r'\n###+\s*(?:追问)?Q\d+[:：]\s*', content)
            for i in range(1, len(blocks)):
                block = blocks[i].strip()
                if not block: continue
                parts = block.split('\n\n', 1)
                q_text = parts[0].strip()
                a_text = parts[1].strip() if len(parts) > 1 else ''
                a_text = _re.sub(r'\n---\s*$', '', a_text).strip()
                if q_text and a_text:
                    qa_list.append({"q": q_text, "a": a_text})
            break
    return jsonify({"name": name, "history": qa_list, "count": len(qa_list)})

@app.route("/api/agents")
def api_agents():
    r = {}
    for n, m in ALL_AGENTS.items():
        round_info = _task_rounds.get(n, {})
        r[n] = {**m, "status":_task_status.get(n,"idle"),
                "results_count":len(_task_results.get(n,[])),
                "ok_count":sum(1 for x in _task_results.get(n,[]) if x.get('ok')),
                "logs":_task_logs.get(n,[]),
                "rounds": round_info}  # 添加轮次信息
    return jsonify(r)

@app.route("/api/run/<name>", methods=["POST"])
def api_run(name):
    if name not in ALL_AGENTS:
        return jsonify({"error":"Unknown"}), 404
    if _task_status.get(name) == "running":
        return jsonify({"error":"Already running"}), 409

    if name in A1_AGENTS:
        # A1: 多轮访谈
        target = lambda: run_a1(name, max_rounds=2)
    else:
        target = lambda: run_stage(name)

    t = threading.Thread(target=target, daemon=True)
    t.start()
    return jsonify({"message":f"{name} started (multi-round interview)"})

# ============================================================
# 新增: 单轮运行 API
# ============================================================
@app.route("/api/run-round/<name>/<int:round_num>", methods=["POST"])
def api_run_round(name, round_num):
    """运行A1指定轮次"""
    if name not in A1_AGENTS:
        return jsonify({"error":"Unknown"}), 404
    if round_num < 1 or round_num > 2:
        return jsonify({"error":"Round must be 1-2"}), 400
    if _task_status.get(name) == "running":
        return jsonify({"error":"Already running"}), 409
    t = threading.Thread(target=lambda: run_a1_single_round(name, round_num), daemon=True)
    t.start()
    return jsonify({"message": f"{name} round {round_num} started"})

@app.route("/api/run-all-a1", methods=["POST"])
def api_run_all_a1():
    """并发运行全部A1 — 5个涉众同时多轮访谈"""
    for n in A1_AGENTS:
        if _task_status.get(n) == "running":
            return jsonify({"error":f"{n} is running"}), 409

    def concurrent():
        threads = []
        for n in A1_AGENTS:
            t = threading.Thread(target=run_a1, args=(n, 2), daemon=True)
            t.start()
            threads.append(t)
        for t in threads:
            t.join()

    threading.Thread(target=concurrent, daemon=True).start()
    return jsonify({"message":"All A1 started concurrently (4 rounds each)"})

@app.route("/api/run-all-a1-round/<int:round_num>", methods=["POST"])
def api_run_all_a1_round(round_num):
    """并发运行全部A1的指定轮次"""
    if round_num < 1 or round_num > 2:
        return jsonify({"error":"Round must be 1-2"}), 400
    for n in A1_AGENTS:
        if _task_status.get(n) == "running":
            return jsonify({"error":f"{n} is running"}), 409

    def concurrent():
        threads = []
        for n in A1_AGENTS:
            t = threading.Thread(target=run_a1_single_round, args=(n, round_num), daemon=True)
            t.start()
            threads.append(t)
        for t in threads:
            t.join()

    threading.Thread(target=concurrent, daemon=True).start()
    return jsonify({"message": f"All A1 round {round_num} started"})

# ============================================================
# 回退相关
# ============================================================
@app.route("/api/rollback-a1/<name>", methods=["POST"])
def api_rollback_a1(name):
    """A2回退触发：清空指定A1的旧结果"""
    if name not in A1_AGENTS:
        return jsonify({"error":"Unknown"}), 404
    with _task_lock:
        _task_results[name] = []
        _task_logs[name] = [f"[A2回退触发] 因A2检测出需求问题，重新获取{A1_AGENTS[name]['target']}的需求"]
        _task_status[name] = "idle"
        _task_rounds[name] = {"current": 0, "total": 2, "rounds_data": {}}
    if _task_status.get("A2") == "done":
        with _task_lock:
            _task_status["A2"] = "idle"
            _task_results["A2"] = []
    return jsonify({"message": f"{name} 已标记为A2回退重运行"})

@app.route("/api/run-rollback-a1/<name>", methods=["POST"])
def api_run_rollback_a1(name):
    """A2回退专用A1运行"""
    if name not in A1_AGENTS:
        return jsonify({"error":"Unknown"}), 404
    if _task_status.get(name) == "running":
        return jsonify({"error":"Already running"}), 409

    def run_rollback_a1_thread():
        meta = A1_AGENTS[name]
        with _task_lock:
            _task_status[name] = "running"
            _task_results[name] = []
            _task_logs[name] = [f"[A2回退] 读取A2反馈，生成针对性问题重新访谈{name}..."]

        try:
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

            log(name, f"[A2回退] iteration={iteration}, problems={len(problems)}")

            DEEPSEEK_KEY = os.environ.get("DEEPSEEK_API_KEY", "")
            if iteration >= 3:
                log(name, "[A2回退] 第3+次回退，启用自主决策模式...")
                # 直接用 v3 引擎跑完整多轮
                run_a1(name, max_rounds=2)  # 迭代3次后简化为2轮
            else:
                from src.agents.crewai_agent_a1_rollback import generate_refetch_questions, ask_stakeholder as rollback_ask
                log(name, f"[A2回退] 生成针对性追问...")
                questions = generate_refetch_questions(name, problems, [])
                if not questions:
                    log(name, "[A2回退] 无法生成追问，使用v3引擎R1")
                    run_a1_single_round(name, 1)
                    return

                results = []
                for i, q in enumerate(questions):
                    labeled_q = f"[根据A2回退提示·第{iteration}轮] {q}"
                    log(name, f"  回退追问{i+1}/{len(questions)}: {q[:50]}...")
                    ok, answer = rollback_ask(name, q)
                    log(name, f"    [{'OK' if ok else 'FAIL'}] {len(answer)}chars")
                    results.append({"q": labeled_q, "a": answer, "ok": ok, "source": "rollback"})
                    with _task_lock:
                        _task_results[name] = list(results)

            ok_n = sum(1 for r in _task_results.get(name, []) if r.get('ok'))
            log(name, f"[A2回退] 完成: {ok_n} OK")
            with _task_lock:
                _task_status[name] = "done"
        except Exception as e:
            log(name, f"ERROR: {str(e)}")
            import traceback
            traceback.print_exc(file=sys.stderr)
            with _task_lock:
                _task_status[name] = "error"

    t = threading.Thread(target=run_rollback_a1_thread, daemon=True)
    t.start()
    return jsonify({"message": f"{name} A2回退重运行已启动"})

@app.route("/api/run-stage/<stage>", methods=["POST"])
def api_run_stage(stage):
    if stage not in STAGE_AGENTS:
        return jsonify({"error":"Unknown stage"}), 404
    if _task_status.get(stage) == "running":
        return jsonify({"error":"Already running"}), 409
    t = threading.Thread(target=lambda: run_stage(stage), daemon=True)
    t.start()
    return jsonify({"message":f"{stage} started"})

@app.route("/api/results/<name>")
def api_results(name):
    if name not in ALL_AGENTS:
        return jsonify({"error":"Unknown"}), 404
    rounds_info = _task_rounds.get(name, {})
    return jsonify({
        "name": name,
        "status": _task_status.get(name, "idle"),
        "results": _task_results.get(name, []),
        "logs": _task_logs.get(name, []),
        "rounds": rounds_info,
    })

@app.route("/api/reset", methods=["POST"])
def api_reset():
    for n in ALL_AGENTS:
        _task_status[n] = "idle"
        _task_results[n] = []
        _task_logs[n] = []
        _task_rounds[n] = {"current": 0, "total": 2, "rounds_data": {}}
    return jsonify({"message":"Reset"})

# ============================================================
# UML 文件服务 (A3)
# ============================================================
@app.route("/api/uml-svg/<path:fname>")
def api_uml_svg(fname):
    summaries_dir = os.path.join(KB_ROOT, "wiki", "summaries")
    fp = os.path.join(summaries_dir, f"{fname}.svg")
    if os.path.exists(fp):
        with open(fp, 'r', encoding='utf-8') as f:
            return f.read(), 200, {'Content-Type': 'image/svg+xml; charset=utf-8'}
    return "SVG not found", 404

@app.route("/api/uml-puml/<path:fname>")
def api_uml_puml(fname):
    summaries_dir = os.path.join(KB_ROOT, "wiki", "summaries")
    fp = os.path.join(summaries_dir, f"{fname}.puml")
    if os.path.exists(fp):
        with open(fp, 'r', encoding='utf-8') as f:
            content = f.read()
        return jsonify({"file": fname, "code": content})
    return jsonify({"error":"not found"}), 404

@app.route("/api/uml-list")
def api_uml_list():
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
# CCB 人工确认
# ============================================================
@app.route("/api/ccb-status")
def api_ccb_status():
    ccb_path = os.path.join(KB_ROOT, "wiki", "feedback", "A5_ccb_status.json")
    if os.path.exists(ccb_path):
        with open(ccb_path, 'r', encoding='utf-8') as f:
            return jsonify(json.load(f))
    return jsonify({"verified": False, "awaiting_ccb": False, "ccb_decision": None})

@app.route("/api/a5-result")
def api_a5_result():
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
    print("  CrewAI Web 控制台 — v3 多轮访谈引擎")
    print("  农资化肥经销管理系统 | A1(2轮×5-6题) → A2→A3→A4→A5→A6")
    print("  http://127.0.0.1:5002")
    print("="*60)
    app.run(host="127.0.0.1", port=5002, debug=True)
