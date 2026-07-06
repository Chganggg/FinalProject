"""
 deepseek-v4-pro 自主需求决策
 读取所有A1 agent定义 + v2需求记录 + A2问题报告
 对每个涉众的未解决问题做出最终决策，追加写入v2文件
"""
import json, ssl, urllib.request, os, sys, time

DEEPSEEK_KEY = os.environ.get("DEEPSEEK_API_KEY", "")
PROJECT_ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
sys.path.insert(0, PROJECT_ROOT)
KB = os.path.join(PROJECT_ROOT, "knowledge_base")

STAKEHOLDERS = ['库管', '业务员', '采购', '财务', '老板']
AGENT_NAMES = {
    '库管': 'src.agents.crewai_agent_库管',
    '业务员': 'src.agents.crewai_agent_业务员',
    '采购': 'src.agents.crewai_agent_采购',
    '财务': 'src.agents.crewai_agent_财务',
    '老板': 'src.agents.crewai_agent_老板',
}


def call_v4_pro(system_prompt, user_prompt):
    data = json.dumps({"model": "deepseek-v4-pro", "messages": [
        {"role": "system", "content": system_prompt},
        {"role": "user", "content": user_prompt}
    ], "temperature": 0.3, "max_tokens": 6000}).encode("utf-8")
    req = urllib.request.Request("https://api.deepseek.com/v1/chat/completions",
        data=data, headers={"Content-Type": "application/json",
                            "Authorization": "Bearer " + DEEPSEEK_KEY}, method="POST")
    ctx = ssl.create_default_context()
    for a in range(1, 4):
        try:
            resp = urllib.request.urlopen(req, context=ctx, timeout=180)
            return json.loads(resp.read().decode("utf-8"))["choices"][0]["message"]["content"]
        except Exception as e:
            if a < 3:
                print(f"  retry {a}/3: {str(e)[:80]}")
                time.sleep(2)
    return None


def load_agent_info(name):
    """读取A1 agent的Role/Goal/Backstory"""
    import importlib
    # map Chinese names to module paths
    name_map = {
        '库管': 'crewai_agent_库管',
        '业务员': 'crewai_agent_业务员',
        '采购': 'crewai_agent_采购',
        '财务': 'crewai_agent_财务',
        '老板': 'crewai_agent_老板',
    }
    mod_name = f"src.agents.{name_map[name]}"
    mod = importlib.import_module(mod_name)
    return {
        "role": getattr(mod, 'ROLE', ''),
        "goal": getattr(mod, 'GOAL', ''),
        "backstory": getattr(mod, 'BACKSTORY', ''),
    }


def load_v2_record(name):
    fp = os.path.join(KB, "raw", "notes", f"{name}-20260622-需求记录-v2.md")
    if os.path.exists(fp):
        with open(fp, 'r', encoding='utf-8') as f:
            return f.read()
    return ""


def load_a2_problems():
    """读取A2反馈中的问题列表"""
    fp = os.path.join(KB, "wiki", "feedback", "A2_rollback_feedback.json")
    if os.path.exists(fp):
        with open(fp, 'r', encoding='utf-8') as f:
            fb = json.load(f)
        return fb.get("iteration", 1), fb.get("failed_stakeholders", {})
    return 1, {}


def decide_for_stakeholder(name, agent_info, v2_content, iteration, problems):
    """v4-pro针对单个涉众做最终决策"""
    print(f"\n{'='*50}")
    print(f"  v4-pro 决策: {name} (第{iteration}轮)")
    print(f"{'='*50}")

    problems_text = json.dumps(problems, ensure_ascii=False, indent=2)[:3000] if problems else "无遗留问题"

    prompt = f"""你是农资化肥经销管理系统的需求决策专家。现在需要对涉众「{name}」的需求做出最终裁决。

【需求获取智能体定义】
角色(Role)：{agent_info['role']}
目标(Goal)：{agent_info['goal']}
背景(Backstory)：{agent_info['backstory']}

【A2/A5检测出的问题（第{iteration}轮）】
{problems_text}

【所有累计需求获取记录】
{v2_content[:10000]}

【任务】
经过{iteration}轮迭代仍未解决的需求，现在由你做出最终决策。
对每个问题进行深度推理，给出明确的量化需求决策。

决策原则：
1. 优先采用涉众明确表达的量化需求
2. 模糊表述参照农资行业标准实践给具体数值
3. 矛盾需求以风险控制优先（老板>财务>库管>业务员>采购）
4. 不可行需求给可行替代方案
5. 每条决策必须有明确理由

【输出格式】
## 深度推理过程
（逐条分析每个问题，说明推理逻辑和决策依据）

## v4-pro 最终需求决策表
| 序号 | 原问题 | 决策类型(量化/替代/采纳/否决) | 最终量化需求 | 决策理由 |

## 本次决策新增/修正的需求条目
（用 FR-xxx 格式列出，每条含优先级/验收标准）
1. FR-{name[:2]}-xxx 需求名称 (P0/P1/P2): 具体描述，验收标准：xxx

## 对剩余未覆盖领域的补充建议
（基于领域知识，补充该涉众可能遗漏的需求）"""

    result = call_v4_pro(
        f"你是农资化肥经销管理系统需求决策专家，专注于{name}领域。",
        prompt
    )
    return result


def append_to_v2(name, decision, iteration):
    """追加v4-pro决策到v2文件"""
    fp = os.path.join(KB, "raw", "notes", f"{name}-20260622-需求记录-v2.md")
    append_text = f"""

---

## v4-pro 自主需求决策（第{iteration}轮·最终裁决）

> 经过 {iteration} 轮需求获取和质量分析，以下需求由 deepseek-v4-pro 基于领域知识做出最终裁决。
> 本次决策综合了所有累计需求记录、A2/A5质量分析报告，以及农资化肥经销行业的专业实践。

{decision}

---

> 以上需求决策由 deepseek-v4-pro 在 {time.strftime('%Y-%m-%d %H:%M:%S')} 自主生成，具有最终效力。
"""

    existing = ""
    if os.path.exists(fp):
        with open(fp, 'r', encoding='utf-8') as f:
            existing = f.read()

    # 删除旧的 v4-pro 决策段落（如果有），避免重复
    import re
    existing = re.sub(r'\n---\n\n## v4-pro 自主需求决策.*', '', existing, flags=re.DOTALL)

    with open(fp, 'w', encoding='utf-8') as f:
        f.write(existing + append_text)

    print(f"  已追加到: {os.path.basename(fp)} ({len(append_text)} chars)")


def main():
    if sys.platform == "win32":
        try:
            sys.stdout.reconfigure(encoding='utf-8', errors='replace')
        except:
            pass

    print("=" * 60)
    print("  deepseek-v4-pro 全涉众自主需求决策")
    print("=" * 60)

    # 读取A2迭代信息
    iteration, failed_list = load_a2_problems()
    print(f"\nA2反馈: 第{iteration}轮, 不通过涉众: {list(failed_list.keys()) if failed_list else '无'}")

    # 对每个涉众做决策
    total = 0
    for name in STAKEHOLDERS:
        print(f"\n>>> 处理 {name} ...")

        # 读取Agent定义
        agent_info = load_agent_info(name)
        print(f"  加载Agent: {len(agent_info['role'])} chars role")

        # 读取v2记录
        v2 = load_v2_record(name)
        print(f"  加载v2记录: {len(v2)} chars")

        # 获取该涉众的问题
        problems = failed_list.get(name, {}).get("problems", []) if failed_list else []
        print(f"  遗留问题: {len(problems)} 个")

        # v4-pro决策
        decision = decide_for_stakeholder(name, agent_info, v2, iteration, problems)
        if decision:
            append_to_v2(name, decision, iteration)
            total += 1
        else:
            print(f"  [FAIL] 决策失败")

        time.sleep(1)

    print(f"\n{'='*60}")
    print(f"  完成: {total}/{len(STAKEHOLDERS)} 涉众决策已追加")
    print(f"{'='*60}")


if __name__ == "__main__":
    main()
