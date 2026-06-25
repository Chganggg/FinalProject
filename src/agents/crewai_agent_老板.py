"""
 CrewAI Agent: 企业经营领域需求分析师 -> 老板
 真正接入 DeepSeek API 生成访谈问题
 API Key: 通过环境变量 DEEPSEEK_API_KEY 配置
"""
import json, ssl, urllib.request, os, time, sys

DEEPSEEK_KEY = os.environ.get("DEEPSEEK_API_KEY", "")

ROLE = """资深企业经营领域需求分析师，12年BI和管理驾驶舱需求分析经验。精通经营数据可视化、利润穿透分析、库存资金占用监控、绩效管理、风险预警体系。理解企业主核心关切：不是功能多全，而是「打开手机就看到此刻真实状况」。擅长用决策场景引导需求。"""

GOAL = """从老板处获取经营决策管理完整需求。覆盖经营看板(驾驶舱)、利润监控、销售趋势(同比环比)、库存周转、客户分析(ABC分级)、绩效管理(多维排名)、风险预警(赊销管控)、远程管理、决策支持、核心痛点。"""

BACKSTORY = """12年管理驾驶舱需求分析。农资老板三焦虑：钱去哪了(利润被库存/应收吞噬)+客户去哪了(流失无预警)+风险在哪(赊销额度和坏账看不见)。过去教训：老板说「看利润」实际要「每单毛利+客户贡献+产品分层+资金效率」四维穿透。方法论：每个需求追溯到「拿到数据后做什么决策」。"""

# ============================================================
# DeepSeek API：根据 Role/Goal/Backstory 生成访谈问题
# ============================================================
def generate_questions():
    """调用 DeepSeek API，基于 Role/Goal/Backstory 生成10个访谈问题"""
    prompt = f"""你是一位专业的需求分析师。请基于以下角色定位，为访谈「老板」生成10个精准的访谈问题。

【你的角色】{ROLE}

【访谈目标】{GOAL}

【你的经验背景】{BACKSTORY}

【访谈对象】老板

要求：
1. 每个问题只聚焦一个具体主题，不要合并多个不相关的子问题
2. 问题要具体、可量化，避免模糊表述
3. 覆盖该涉众的全部职责领域
4. 包含跨部门协作的接口需求
5. 包含日常痛点和改进期望
6. 问题之间不要重复

请严格按以下格式输出，每行一个问题：
Q1: （问题内容）
Q2: （问题内容）
...
Q10: （问题内容）"""

    data = json.dumps({
        "model": "deepseek-v4-flash",
        "messages": [
            {"role": "system", "content": "你是一位专业的需求分析师，擅长设计精准的访谈问题。请严格按照要求的格式输出。"},
            {"role": "user", "content": prompt}
        ],
        "temperature": 0.8,
        "max_tokens": 2000
    }).encode("utf-8")

    req = urllib.request.Request(
        "https://api.deepseek.com/v1/chat/completions",
        data=data,
        headers={
            "Content-Type": "application/json; charset=utf-8",
            "Authorization": "Bearer " + DEEPSEEK_KEY
        },
        method="POST"
    )
    ctx = ssl.create_default_context()

    for attempt in range(1, 4):
        try:
            resp = urllib.request.urlopen(req, context=ctx, timeout=60)
            result = json.loads(resp.read().decode("utf-8"))
            content = result["choices"][0]["message"]["content"]

            # 解析 Q1: ... Q2: ... 格式
            questions = []
            for line in content.strip().split('\n'):
                line = line.strip()
                if not line:
                    continue
                # 匹配 "Q1: xxx" "Q1. xxx" "1. xxx" "1) xxx" 等格式
                import re
                m = re.match(r'(?:Q\d+[.:]\s*|\d+[.)]\s*)', line)
                if m:
                    q = line[m.end():].strip()
                    if len(q) > 8:
                        questions.append(q)

            if len(questions) >= 8:
                print(f"  [DeepSeek] 成功生成 {len(questions)} 个问题 (attempt {attempt})")
                return questions[:10]
            else:
                print(f"  [DeepSeek] 只解析到 {len(questions)} 个问题，重试...")
                if attempt < 3:
                    time.sleep(1)

        except Exception as e:
            print(f"  [DeepSeek] API错误 (attempt {attempt}): {str(e)[:100]}")
            if attempt < 3:
                time.sleep(2)

    print("  [DeepSeek] 问题生成失败")
    return None

# ============================================================
# 涉众网站 API：向涉众提问
# ============================================================
def ask_stakeholder(question, max_retries=5):
    """调用涉众网站 API 获取回答"""
    url = "https://210.34.148.101:5000/api/chat"
    data = json.dumps({"project_id":"04","stakeholder":"老板","phase":"v2","question":question}).encode("utf-8")
    ctx = ssl.create_default_context()
    ctx.check_hostname = False
    ctx.verify_mode = ssl.CERT_NONE
    for attempt in range(1, max_retries+1):
        try:
            req = urllib.request.Request(url, data=data, headers={"Content-Type":"application/json; charset=utf-8"}, method="POST")
            resp = urllib.request.urlopen(req, context=ctx, timeout=120)
            answer = json.loads(resp.read().decode("utf-8")).get("answer","")
            if len(answer) > 100:
                return (True, answer)
            if attempt < max_retries:
                print("    retry " + str(attempt) + "/" + str(max_retries) + "...", end=" ", flush=True)
                time.sleep(2)
            else:
                return (False, "[retry" + str(max_retries) + "x, " + str(len(answer)) + "chars] " + answer)
        except Exception as e:
            if attempt < max_retries:
                print("    retry " + str(attempt) + "/" + str(max_retries) + "...", end=" ", flush=True)
                time.sleep(2)
            else:
                return (False, "[retry" + str(max_retries) + "x] " + str(e)[:150])
    return (False, "unknown")

# ============================================================
# 主流程
# ============================================================
def run(notes_dir="knowledge_base/raw/notes"):
    os.makedirs(notes_dir, exist_ok=True)
    ts = "20260622"

    # Step 1: DeepSeek 生成问题
    print("=" * 50)
    print("[老板] Step 1: DeepSeek 根据 Role/Goal/Backstory 生成访谈问题...")
    questions = generate_questions()
    if not questions:
        print("[老板] ERROR: 无法生成问题")
        return []
    for j, q in enumerate(questions):
        print("  Q" + str(j+1) + ": " + q[:80] + ("..." if len(q)>80 else ""))

    # Step 2: 逐个向涉众网站提问
    print("[老板] Step 2: 向涉众网站提问（共" + str(len(questions)) + "题）...")
    results = []
    for i, q in enumerate(questions):
        print("  Q" + str(i+1) + "/" + str(len(questions)) + ": " + q[:50] + "...", end=" ", flush=True)
        ok, answer = ask_stakeholder(q)
        print("[" + ("OK" if ok else "FAIL") + "] " + str(len(answer)) + "chars")
        results.append({"q": q, "a": answer, "ok": ok})
        if i < len(questions) - 1:
            time.sleep(0.3)

    # Step 3: 保存
    filename = os.path.join(notes_dir, "老板-" + ts + "-需求记录-v2.md")
    lines = []
    lines.append("# 老板 -- 需求获取记录（v2 第二轮·第二次描述）")
    lines.append("")
    lines.append("## 访谈者信息")
    lines.append("- **角色**: 企业经营领域需求分析师")
    lines.append("- **问题生成**: DeepSeek API (deepseek-chat) 根据 Role/Goal/Backstory 动态生成")
    lines.append("- **涉众回答**: 涉众对话平台 https://210.34.148.101:5000/project/04")
    lines.append("")
    lines.append("## 文档元数据")
    lines.append("| 属性 | 内容 |")
    lines.append("|------|------|")
    lines.append("| 访谈对象 | 老板 |")
    lines.append("| 访谈者 | 企业经营领域需求分析师 |")
    lines.append("| 问题来源 | DeepSeek 动态生成（每次运行不同） |")
    lines.append("| 回答来源 | 涉众平台 API |")
    lines.append("| 访谈时间 | " + ts + " |")
    lines.append("| 问题数 | " + str(len(questions)) + " |")
    ok_n = sum(1 for r in results if r["ok"])
    lines.append("| 成功 | " + str(ok_n) + " | 失败 | " + str(len(results)-ok_n) + " |")
    lines.append("")
    lines.append("---")
    lines.append("")
    lines.append("## DeepSeek 生成的访谈问题")
    lines.append("")
    for j, q in enumerate(questions):
        lines.append(str(j+1) + ". " + q)
    lines.append("")
    lines.append("---")
    lines.append("")
    lines.append("## 涉众回答")
    lines.append("")
    for j, r in enumerate(results):
        lines.append("### Q" + str(j+1) + ": " + r["q"])
        lines.append("")
        lines.append(r["a"])
        lines.append("")
        lines.append("---")
        lines.append("")
    with open(filename, "w", encoding="utf-8") as f:
        f.write("\\n".join(lines))
    print("[老板] done: " + str(ok_n) + "/" + str(len(results)) + " OK -> " + filename)
    return results

if __name__ == "__main__":
    if sys.platform == "win32":
        try: sys.stdout.reconfigure(encoding="utf-8", errors="replace")
        except: pass
    run()
