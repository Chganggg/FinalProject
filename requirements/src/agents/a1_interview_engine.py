"""
============================================================================
 A1 访谈引擎 (v3.1) — 精简全面模式
 农资化肥经销管理系统 — 需求获取智能体共享引擎

 核心改进：
   1. 2轮 × 5-6个全面问题 = 10-12题/涉众 (减少数量，增加每题覆盖面)
   2. 每题覆盖一个完整功能模块 (正常流程+业务规则+异常处理+量化指标+跨部门)
   3. 第2轮基于第1轮回答动态追问异常/边界/跨部门/深层需求
   4. 覆盖率追踪 + 缺失领域自动补问

 用法:
   from src.agents.a1_interview_engine import InterviewEngine, StakeholderConfig
   engine = InterviewEngine(config)
   results = engine.run()
============================================================================
"""
import json, ssl, urllib.request, os, time, sys, re
from datetime import datetime
from typing import List, Dict, Tuple, Optional, Any

DEEPSEEK_KEY = os.environ.get("DEEPSEEK_API_KEY", "")
DEEPSEEK_API = "https://api.deepseek.com/v1/chat/completions"
STAKEHOLDER_API = "https://210.34.148.101:5000/api/chat"


# ============================================================
# 涉众配置
# ============================================================
class StakeholderConfig:
    """单个涉众的完整配置"""

    def __init__(self, stakeholder: str, role: str, goal: str, backstory: str,
                 coverage_areas: List[Dict[str, str]], priority_areas: List[str] = None):
        self.stakeholder = stakeholder
        self.role = role
        self.goal = goal
        self.backstory = backstory
        self.coverage_areas = coverage_areas
        self.priority_areas = priority_areas or []

    def coverage_summary(self) -> str:
        lines = []
        for i, area in enumerate(self.coverage_areas):
            lines.append(f"{i+1}. {area['name']}: {area['description']}")
        return "\n".join(lines)

    def module_groups(self) -> List[Dict]:
        """
        将10个覆盖领域合并为 5-6 个功能模块组。
        每个模块组包含1-2个相关领域，用于设计一个全面问题覆盖。
        """
        areas = self.coverage_areas
        n = len(areas)
        if n <= 5:
            # 每个领域一个问题
            return [{"name": a['name'], "areas": [a], "description": a['description']} for a in areas]

        # 合并相邻领域为模块组: 目标 5-6 组
        groups = []
        group_size = max(1, n // 6) if n >= 10 else 1
        # 手动配对: 前8个两两配对, 后2个单独
        if n >= 10:
            for i in range(0, 8, 2):
                a1, a2 = areas[i], areas[i+1]
                groups.append({
                    "name": f"{a1['name']}与{a2['name']}",
                    "areas": [a1, a2],
                    "description": f"{a1['description']}；{a2['description']}"
                })
            for i in range(8, n):
                groups.append({
                    "name": areas[i]['name'],
                    "areas": [areas[i]],
                    "description": areas[i]['description']
                })
        else:
            # 小于10个，每2个一组
            for i in range(0, n, 2):
                if i + 1 < n:
                    a1, a2 = areas[i], areas[i+1]
                    groups.append({
                        "name": f"{a1['name']}与{a2['name']}",
                        "areas": [a1, a2],
                        "description": f"{a1['description']}；{a2['description']}"
                    })
                else:
                    groups.append({
                        "name": areas[i]['name'],
                        "areas": [areas[i]],
                        "description": areas[i]['description']
                    })

        return groups


# ============================================================
# 访谈引擎
# ============================================================
class InterviewEngine:
    """
    精简全面访谈引擎 (v3.1)

    流程:
      Round 1 (模块化全面访谈): 5-6 题
        — 每题覆盖一个功能模块组，引导涉众全面描述
        — 包含: 正常流程 → 业务规则 → 量化指标 → 异常处理 → 跨部门接口

      Round 2 (异常边界+深挖补缺): 5-6 题
        — 基于 R1 回答，追问异常场景、跨部门接口、深层痛点
        — 补齐 R1 中未充分覆盖的细节
    """

    def __init__(self, config: StakeholderConfig, notes_dir: str = None):
        self.cfg = config
        self.notes_dir = notes_dir or os.path.join(
            os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))),
            "knowledge_base", "raw", "notes"
        )
        self.all_qa = []
        self.ts = datetime.now().strftime("%Y%m%d_%H%M%S")

    # ============================================================
    # DeepSeek API
    # ============================================================
    def _call_deepseek(self, system_prompt: str, user_prompt: str,
                       temperature: float = 0.7, max_tokens: int = 4000,
                       model: str = "deepseek-v4-flash") -> Optional[str]:
        data = json.dumps({
            "model": model,
            "messages": [
                {"role": "system", "content": system_prompt},
                {"role": "user", "content": user_prompt}
            ],
            "temperature": temperature,
            "max_tokens": max_tokens
        }).encode("utf-8")
        ctx = ssl.create_default_context()
        for attempt in range(1, 4):
            try:
                req = urllib.request.Request(DEEPSEEK_API, data=data,
                    headers={"Content-Type": "application/json; charset=utf-8",
                             "Authorization": "Bearer " + DEEPSEEK_KEY}, method="POST")
                resp = urllib.request.urlopen(req, context=ctx, timeout=90)
                result = json.loads(resp.read().decode("utf-8"))
                return result["choices"][0]["message"]["content"]
            except Exception as e:
                print(f"  [DeepSeek] API错误 (attempt {attempt}): {str(e)[:100]}")
                if attempt < 3: time.sleep(2)
        return None

    # ============================================================
    # 涉众 API
    # ============================================================
    def _ask_stakeholder(self, question: str, max_retries: int = 5) -> Tuple[bool, str]:
        data = json.dumps({
            "project_id": "04", "stakeholder": self.cfg.stakeholder,
            "phase": "v3", "question": question
        }).encode("utf-8")
        ctx = ssl.create_default_context()
        ctx.check_hostname = False; ctx.verify_mode = ssl.CERT_NONE
        for attempt in range(1, max_retries + 1):
            try:
                req = urllib.request.Request(STAKEHOLDER_API, data=data,
                    headers={"Content-Type": "application/json; charset=utf-8"}, method="POST")
                resp = urllib.request.urlopen(req, context=ctx, timeout=120)
                answer = json.loads(resp.read().decode("utf-8")).get("answer", "")
                if len(answer) > 100: return (True, answer)
                if attempt < max_retries: time.sleep(2)
                else: return (False, f"[retry{max_retries}x, {len(answer)}chars] {answer}")
            except Exception as e:
                if attempt < max_retries: time.sleep(2)
                else: return (False, f"[retry{max_retries}x] {str(e)[:150]}")
        return (False, "unknown")

    # ============================================================
    # 问题解析
    # ============================================================
    def _parse_questions(self, text: str) -> List[str]:
        questions = []
        for line in text.strip().split('\n'):
            line = line.strip()
            if not line: continue
            m = re.match(r'(?:Q\d+[.:、]\s*|\d+[.)、]\s*|\*\*\d+\*\*[.:、]?\s*)', line)
            if m:
                q = line[m.end():].strip()
                if len(q) > 10: questions.append(q)
        return questions

    # ============================================================
    # R1: 模块化全面访谈 (5-6 题，每题覆盖一个功能模块组)
    # ============================================================
    def _generate_round1_questions(self) -> List[str]:
        """
        Round 1: 每个问题覆盖一个完整的功能模块组。
        问题设计要求涉众从以下维度全面回答：
        - 该模块的日常工作流程（从开始到结束的完整步骤）
        - 关键业务规则和量化指标（数值、阈值、时间、比例）
        - 常见的异常情况和处理方式
        - 跨部门协作的接口需求
        - 当前最痛的点
        """
        groups = self.cfg.module_groups()
        modules_text = "\n".join([
            f"模块{i+1}「{g['name']}」: {g['description']}"
            for i, g in enumerate(groups)
        ])

        # 收集每个模块的关键问题作为参考
        ref_questions = []
        for i, g in enumerate(groups):
            for a in g['areas']:
                kqs = a.get('key_questions', [])
                if kqs:
                    ref_questions.append(f"【{a['name']}参考点】{'; '.join(kqs[:3])}")
        ref_text = "\n".join(ref_questions) if ref_questions else "（无）"

        system_prompt = """你是资深需求分析师，擅长设计高度全面的访谈问题。
你的问题不是简单的一问一答，而是引导涉众对一个功能模块做完整的端到端描述。"""

        user_prompt = f"""你是{self.cfg.role}

【访谈目标】{self.cfg.goal}

【你的经验】{self.cfg.backstory}

【访谈对象】{self.cfg.stakeholder}

【需覆盖的功能模块 — 共{len(groups)}个】
{modules_text}

【各模块关键参考点】
{ref_text}

【任务：设计 {len(groups)} 个全面访谈问题】
为每个功能模块设计一个综合性问题。每个问题要引导涉众全面描述该模块：

要求——每个问题必须同时覆盖以下5个维度：
1. **正常流程**：这个模块涉及的日常工作从头到尾怎么做的？有哪些步骤和环节？
2. **业务规则**：涉及哪些量化规则（数量/时间/金额/比例/审批级别）？
3. **异常处理**：出错了/不满足条件时怎么办？哪些情况需要升级处理？
4. **跨部门协作**：需要从谁那里获取什么信息？需要向谁提供什么结果？时效要求？
5. **当前痛点**：这个模块目前最耗时/最易出错的环节是什么？最期望怎么改进？

问题设计原则：
- 每个问题就是一个完整的访谈话题，可以引出500-2000字的详细回答
- 使用追问式结构："请描述...包括...具体来说...另外..."
- 避免是/否问题或用"有没有"开头
- 优先追问具体数值（多少天、多少元、多少%、几级审批）

【输出格式】
严格每行一个综合问题，{len(groups)}个问题：
Q1: （模块1的全面访谈问题，覆盖该模块全维度）
Q2: （模块2的全面访谈问题，覆盖该模块全维度）
...
Q{len(groups)}: （模块{len(groups)}的全面访谈问题）"""

        result = self._call_deepseek(system_prompt, user_prompt, temperature=0.8, max_tokens=3500)
        questions = self._parse_questions(result) if result else []
        if len(questions) < len(groups) - 1:
            # 降级：直接按模块组模板生成（不依赖 API）
            print(f"  [Engine] API未返回足够问题({len(questions)}/{len(groups)}), 使用模板降级生成...")
            qs = []
            for g in groups:
                area_names = "、".join(a['name'] for a in g['areas'])
                # 简短模板：只给模块名和核心引导，不塞具体参考问题导致问题过长
                q = (f"请详细描述「{area_names}」相关的日常工作：完整流程是怎样的（每一步涉及哪些操作和人员）？"
                     f"有哪些关键的量化业务规则（比如时间要求、数量限制、金额阈值、审批级别等，请给出具体数值）？"
                     f"出现异常情况时分别怎么处理？这个模块目前最让你头疼的是什么？")
                qs.append(q)
            return qs[:len(groups)]
        return questions[:len(groups)]

    # ============================================================
    # R2: 异常边界+跨部门深挖+补缺 (5-6 题)
    # ============================================================
    def _generate_round2_questions(self, round1_qa: List[Dict]) -> List[str]:
        """
        Round 2: 基于 R1 的回答，深度追问：
        - R1 中暴露的模糊点/缺失点
        - 跨部门协作的具体接口细节
        - 异常场景和边界条件
        - 深层痛点和改进期望
        """
        qa_text = self._format_qa_for_prompt(round1_qa, max_chars=8000)

        system_prompt = """你是资深需求分析师，擅长从大量回答中定位模糊点、缺失点和需要深挖的细节。
你的任务是仔细分析第1轮回答，找出5-6个最需要追问的方向。"""

        user_prompt = f"""你是{self.cfg.role}，正在访谈{self.cfg.stakeholder}。

【第1轮 Q&A — 仔细阅读，找出缺失和模糊之处】
{qa_text}

【覆盖领域全清单（核对哪些没讲到）】
{self.cfg.coverage_summary()}

【任务：设计 5-6 个深度追问】

请仔细分析第1轮回答，找出以下问题并设计追问：

1. **模糊点追问（2个）**：R1回答中哪些地方用了模糊词（"差不多"/"大概"/"一般"/"看情况"）？
   对着这些点追问具体数值和精确规则。

2. **异常边界追问（1-2个）**：R1主要描述了正常流程，哪些异常场景被忽略了？
   追问：数据不准怎么办？审批人不批怎么办？系统坏了怎么办？旺季/淡季有区别吗？

3. **跨部门接口追问（1个）**：R1中提到的跨部门协作，其具体信息格式、传递方式、时效要求各是什么？

4. **深度痛点追问（1个）**：R1提到的痛点，追问到根因：为什么痛？痛了多久？试过什么解决方案？理想状态是什么？

要求：
- 每个追问要直接引用 R1 原回答中的具体表述作为引子
- 每个追问也是一个全面问题，引导涉众展开详细描述（而非简短回答）
- 确保所有覆盖领域都有触及，没提到的领域优先追问

【输出格式】严格每行一个追问：
Q1: （追问内容）
...
Q5: （追问内容）
Q6: （追问内容，如需要）"""

        result = self._call_deepseek(system_prompt, user_prompt, temperature=0.5, max_tokens=3000)
        questions = self._parse_questions(result) if result else []
        if not questions:
            # 降级：通用追问（不依赖 API）
            print(f"  [Engine] API未返回R2问题, 使用通用追问模板...")
            qs = [
                f"在第1轮中你提到了一些日常操作流程，能否补充说明：这些流程中哪些环节最容易出错？出错了分别怎么纠正？谁来负责？有什么检查机制？",
                f"关于你提到的业务规则，请把模糊的地方具体化：各个阈值/时限/比例的确切数值是多少？这些数值是谁定的、依据什么标准？多久调整一次？",
                f"在第1轮中你提到了跨部门协作，请具体说明：你从其他部门接收什么信息、什么格式、通过什么方式传递、时效要求是多少？你给其他部门提供什么信息、频率、对方用来做什么？",
                f"关于异常和边界场景：你经历过的最大异常是什么（最大损失/最长延迟/最严重错误）？当时怎么处理的、花了多久？系统应该怎么帮你预防或快速应对这类异常？",
                f"回顾所有讨论，你最希望系统改进的3件事是什么？按优先级排序，每件事描述理想状态（完美的系统应该怎么做）？",
                f"还有什么我没有问到但你觉得对系统设计很重要的事情？任何补充都可以。"
            ]
            return qs[:6]
        return questions[:6]

    # ============================================================
    # 工具方法
    # ============================================================
    def _format_qa_for_prompt(self, qa_list: List[Dict], max_chars: int = 6000) -> str:
        lines = []; total = 0
        for i, qa in enumerate(qa_list):
            q_text = qa.get('q', '')[:300]
            a_text = qa.get('a', '')[:600]
            entry = f"Q{i+1}: {q_text}\nA{i+1}: {a_text}\n\n"
            if total + len(entry) > max_chars:
                lines.append(f"\n... (共{len(qa_list)}个QA，截断) ...")
                break
            lines.append(entry); total += len(entry)
        return "\n".join(lines)

    def _analyze_coverage(self, qa_list: List[Dict]) -> set:
        all_text = " ".join([qa.get('q','')+" "+qa.get('a','')[:300] for qa in qa_list])
        covered = set()
        for area in self.cfg.coverage_areas:
            keywords = area.get('keywords', [area['name']])
            if any(kw in all_text for kw in keywords):
                covered.add(area['name'])
        return covered

    # ============================================================
    # 执行单轮
    # ============================================================
    def _run_round(self, round_num: int, questions: List[str], round_name: str) -> List[Dict]:
        print(f"\n{'='*50}")
        print(f"[{self.cfg.stakeholder}] Round {round_num}: {round_name} ({len(questions)}题)")
        print(f"{'='*50}")
        results = []
        for i, q in enumerate(questions):
            print(f"  R{round_num} Q{i+1}/{len(questions)}: {q[:80]}...", end=" ", flush=True)
            ok, answer = self._ask_stakeholder(q)
            status = "OK" if ok else "FAIL"
            print(f"[{status}] {len(answer)}chars")
            results.append({"q": q, "a": answer, "ok": ok, "round": round_num, "round_name": round_name})
            if i < len(questions) - 1: time.sleep(0.3)
        return results

    # ============================================================
    # 主流程
    # ============================================================
    def run(self, max_rounds: int = 2, callback=None) -> Dict[str, Any]:
        print("=" * 60)
        print(f"[{self.cfg.stakeholder}] 精简全面访谈 (v3.1) 开始")
        print(f"[{self.cfg.stakeholder}] 覆盖领域: {len(self.cfg.coverage_areas)} 个 → {len(self.cfg.module_groups())} 个功能模块组")
        print(f"[{self.cfg.stakeholder}] 计划: {max_rounds} 轮 × 5-6题 = 10-12题 (每题覆盖完整模块)")
        print("=" * 60)

        all_rounds = []

        # Round 1: 模块化全面访谈
        if max_rounds >= 1:
            print(f"\n[{self.cfg.stakeholder}] 生成 R1 模块化全面访谈问题...")
            r1_questions = self._generate_round1_questions()
            if not r1_questions:
                print(f"[{self.cfg.stakeholder}] ERROR: R1 问题生成失败")
                return self._build_error_result("R1问题生成失败")
            for j, q in enumerate(r1_questions):
                print(f"  R1 Q{j+1}: {q[:100]}...")
            r1_results = self._run_round(1, r1_questions, "模块化全面访谈")
            self.all_qa.extend(r1_results)
            all_rounds.append({"round": 1, "name": "模块化全面访谈", "questions": r1_questions, "results": r1_results})
            if callback: callback(1, "模块化全面访谈", r1_results)

        # Round 2: 异常边界+深挖补缺
        if max_rounds >= 2:
            print(f"\n[{self.cfg.stakeholder}] 生成 R2 异常边界+深挖补缺问题...")
            r2_questions = self._generate_round2_questions(self.all_qa)
            if r2_questions:
                for j, q in enumerate(r2_questions):
                    print(f"  R2 Q{j+1}: {q[:100]}...")
                r2_results = self._run_round(2, r2_questions, "异常边界+深挖补缺")
                self.all_qa.extend(r2_results)
                all_rounds.append({"round": 2, "name": "异常边界+深挖补缺", "questions": r2_questions, "results": r2_results})
                if callback: callback(2, "异常边界+深挖补缺", r2_results)
            else:
                print(f"[{self.cfg.stakeholder}] R2 问题生成失败，跳过")

        # 保存
        os.makedirs(self.notes_dir, exist_ok=True)
        file_path = self._save_results(all_rounds)
        coverage_report = self._build_coverage_report()

        ok_count = sum(1 for qa in self.all_qa if qa.get('ok'))
        total_qa = len(self.all_qa)
        print(f"\n[{self.cfg.stakeholder}] 访谈完成!")
        print(f"  轮次: {len(all_rounds)}, 问题: {total_qa}, OK: {ok_count}/{total_qa}")
        print(f"  输出: {file_path}")

        return {
            "stakeholder": self.cfg.stakeholder,
            "total_rounds": len(all_rounds),
            "total_qa": total_qa,
            "ok_count": ok_count,
            "all_qa": self.all_qa,
            "rounds": all_rounds,
            "coverage_report": coverage_report,
            "file_path": file_path,
        }

    def run_single_round(self, round_num: int, custom_questions: List[str] = None) -> Dict:
        round_names = {1: "模块化全面访谈", 2: "异常边界+深挖补缺"}
        name = round_names.get(round_num, f"第{round_num}轮")
        if custom_questions:
            questions = custom_questions
        else:
            generators = {
                1: lambda: self._generate_round1_questions(),
                2: lambda: self._generate_round2_questions(self.all_qa),
            }
            gen = generators.get(round_num, generators[1])
            questions = gen()
        if not questions: return {"error": "问题生成失败", "round": round_num}
        results = self._run_round(round_num, questions, name)
        self.all_qa.extend(results)
        return {"round": round_num, "name": name, "questions": questions,
                "results": results, "ok_count": sum(1 for r in results if r['ok']), "total": len(results)}

    def generate_questions_for_round(self, round_num: int) -> List[str]:
        generators = {
            1: lambda: self._generate_round1_questions(),
            2: lambda: self._generate_round2_questions(self.all_qa),
        }
        gen = generators.get(round_num, generators[1])
        return gen()

    def ask_custom_question(self, question: str) -> Tuple[bool, str]:
        ok, answer = self._ask_stakeholder(question)
        self.all_qa.append({"q": question, "a": answer, "ok": ok, "round": 0, "round_name": "手动追问"})
        return ok, answer

    # ============================================================
    # 保存与报告
    # ============================================================
    def _save_results(self, all_rounds: List[Dict]) -> str:
        timestamp = datetime.now().strftime("%Y%m%d")
        filename = os.path.join(self.notes_dir, f"{self.cfg.stakeholder}-{timestamp}-需求记录-v3.md")
        lines = [
            f"# {self.cfg.stakeholder} — 需求获取记录（v3.1 精简全面访谈）",
            "",
            "## 访谈者信息",
            f"- **角色**: {self.cfg.role}",
            f"- **访谈方法**: 2轮 × 5-6个全面问题 = 10-12题 (每题覆盖完整功能模块)",
            f"- **涉众平台**: https://210.34.148.101:5000/project/04",
            f"- **生成时间**: {datetime.now().strftime('%Y-%m-%d %H:%M:%S')}",
            "",
            "## 访谈元数据",
        ]
        total_qa = sum(len(r['results']) for r in all_rounds)
        total_ok = sum(sum(1 for qa in r['results'] if qa.get('ok')) for r in all_rounds)
        lines.append("| 属性 | 内容 |")
        lines.append("|------|------|")
        lines.append(f"| 总轮次 | {len(all_rounds)} |")
        lines.append(f"| 总问题数 | {total_qa} |")
        lines.append(f"| 成功回答数 | {total_ok} |")
        lines.append(f"| 成功率 | {total_ok*100//total_qa if total_qa else 0}% |")
        lines.append("")

        for rnd in all_rounds:
            lines.append(f"---")
            lines.append(f"## 第{rnd['round']}轮：{rnd['name']}")
            lines.append("")
            for j, q in enumerate(rnd['questions']):
                lines.append(f"**Q{j+1}:** {q}")
                lines.append("")
                qa = rnd['results'][j] if j < len(rnd['results']) else {}
                status = "✅" if qa.get('ok') else "❌"
                lines.append(f"{status} **A{j+1}:** {qa.get('a', '(无回答)')}")
                lines.append("")

        # 需求摘要
        lines.append("---")
        lines.append("## 需求摘要（AI提取）")
        summary = self._generate_summary()
        lines.append(summary)

        cov = self._build_coverage_report()
        lines.append("---")
        lines.append("## 覆盖率报告")
        lines.append(f"- 总覆盖领域: {len(self.cfg.coverage_areas)}")
        lines.append(f"- 已覆盖: {len(cov['covered'])}")
        if cov['uncovered']:
            lines.append(f"- 未充分覆盖: {', '.join(cov['uncovered'])}")

        with open(filename, "w", encoding="utf-8") as f:
            f.write("\n".join(lines))
        return filename

    def _generate_summary(self) -> str:
        qa_text = self._format_qa_for_prompt(self.all_qa, max_chars=8000)
        if not qa_text: return "（无记录）"
        prompt = f"""从以下访谈记录提取结构化需求摘要：
{qa_text}
【输出格式】
### 功能需求（具体，带量化指标）
### 业务规则（约束/公式/审批/阈值）
### 跨部门接口（信息传递/格式/时效）
### 核心痛点（根因/影响/期望改进）
### 待补充项"""
        result = self._call_deepseek("你是需求分析师，从访谈提取结构化需求。", prompt, temperature=0.3, max_tokens=2000)
        return result or "（生成失败）"

    def _build_coverage_report(self) -> Dict:
        covered = self._analyze_coverage(self.all_qa)
        uncovered = [a['name'] for a in self.cfg.coverage_areas if a['name'] not in covered]
        return {
            "total_areas": len(self.cfg.coverage_areas),
            "covered": list(covered),
            "uncovered": uncovered,
            "coverage_rate": f"{len(covered)*100//len(self.cfg.coverage_areas)}%",
        }

    def _build_error_result(self, reason: str) -> Dict:
        return {"stakeholder": self.cfg.stakeholder, "total_rounds": 0, "total_qa": 0,
                "ok_count": 0, "all_qa": [], "rounds": [], "coverage_report": {}, "file_path": "", "error": reason}


# ============================================================
# 便捷工厂
# ============================================================
def make_config(stakeholder: str, role: str, goal: str, backstory: str,
                coverage_areas: List[Dict], priority_areas: List[str] = None) -> StakeholderConfig:
    return StakeholderConfig(stakeholder, role, goal, backstory, coverage_areas,
                             priority_areas or [a['name'] for a in coverage_areas[:3]])


if __name__ == "__main__":
    if sys.platform == "win32":
        try: sys.stdout.reconfigure(encoding="utf-8", errors="replace")
        except: pass
    # 快速测试
    config = StakeholderConfig("库管", "测试分析师", "测试目标", "测试背景",
        [{"name":"入库验收","description":"测试","keywords":["入库"],"key_questions":["入库流程？"]}])
    engine = InterviewEngine(config)
    print(f"模块组: {len(config.module_groups())}")
    print("引擎 v3.1 加载成功")
