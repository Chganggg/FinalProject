"""
============================================================================
 run_all_agents.py -- CrewAI 多智能体需求获取系统
 农资化肥经销管理系统（选题04）

 5个领域需求分析师Agent，分别访谈5个涉众角色：

   Agent                        访谈对象        访谈方式
   ─────────────────────────────────────────────────────
   仓库管理领域需求分析师    ->  库管（仓库管理员）   网站API
   销售业务领域需求分析师    ->  业务员（销售专员）   网站API
   采购供应链领域需求分析师  ->  采购（采购专员）     网站API
   财务系统领域需求分析师    ->  财务（财务专员）     网站API
   企业经营领域需求分析师    ->  老板（企业所有者）   网站API

 用法:
   python agents/run_all_agents.py          # 运行全部5个Agent
   python agents/run_all_agents.py --list    # 列出所有Agent
   python agents/run_all_agents.py 库管      # 只运行指定Agent
============================================================================
"""
import sys, os, time

sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))

from src.agents.crewai_agent_库管 import ROLE as R1, GOAL as G1, BACKSTORY as B1, run as run1
from src.agents.crewai_agent_业务员 import ROLE as R2, GOAL as G2, BACKSTORY as B2, run as run2
from src.agents.crewai_agent_采购 import ROLE as R3, GOAL as G3, BACKSTORY as B3, run as run3
from src.agents.crewai_agent_财务 import ROLE as R4, GOAL as G4, BACKSTORY as B4, run as run4
from src.agents.crewai_agent_老板 import ROLE as R5, GOAL as G5, BACKSTORY as B5, run as run5

if sys.platform == 'win32':
    try: sys.stdout.reconfigure(encoding='utf-8', errors='replace')
    except: pass

AGENTS = {
    "库管":   {"run": run1, "role": R1, "goal": G1, "backstory": B1,
               "title": "仓库管理领域需求分析师", "target": "库管（仓库管理员）"},
    "业务员": {"run": run2, "role": R2, "goal": G2, "backstory": B2,
               "title": "销售业务领域需求分析师", "target": "业务员（销售专员）"},
    "采购":   {"run": run3, "role": R3, "goal": G3, "backstory": B3,
               "title": "采购供应链领域需求分析师", "target": "采购（采购专员）"},
    "财务":   {"run": run4, "role": R4, "goal": G4, "backstory": B4,
               "title": "财务系统领域需求分析师", "target": "财务（财务专员）"},
    "老板":   {"run": run5, "role": R5, "goal": G5, "backstory": B5,
               "title": "企业经营领域需求分析师", "target": "老板（企业所有者）"},
}

def print_header():
    print("=" * 60)
    print("  CrewAI 多智能体需求获取系统")
    print("  农资化肥经销管理系统（选题04）")
    print("=" * 60)
    print(f"  Agent数量: {len(AGENTS)} 位领域需求分析师")
    print(f"  访谈对象: 5 位涉众角色")
    print(f"  访谈方式: 涉众对话平台 https://210.34.148.101:5000/")
    print(f"  每Agent: 3 段结构化访谈（共{len(AGENTS)*3}段）")
    print(f"  知识库:   raw/notes/{{角色}}-20260622-需求记录.md")
    print("=" * 60)

def print_agents_table():
    """打印Agent-涉众对照表"""
    print("\n  Agent（需求分析师）              访谈对象（涉众）")
    print("  " + "-" * 52)
    for name, info in AGENTS.items():
        print(f"  {info['title']:<22} -> {info['target']}")
    print()

def run_all(notes_dir="knowledge_base/raw/notes"):
    print_header()
    print_agents_table()

    all_results = {}
    total_ok, total_fail = 0, 0
    start = time.time()

    for i, (name, info) in enumerate(AGENTS.items()):
        print(f"\n>>> [{i+1}/{len(AGENTS)}] {info['title']}")
        print(f"    访谈对象: {info['target']}")
        results = info['run'](notes_dir)
        all_results[name] = results
        ok = sum(1 for r in results if r['success'])
        fail = len(results) - ok
        total_ok += ok; total_fail += fail
        print(f"<<< [{i+1}/{len(AGENTS)}] {name}: {ok} OK / {fail} FAIL")

    elapsed = time.time() - start

    print("\n" + "=" * 60)
    print("  需求访谈完成 -- 汇总报告")
    print("=" * 60)
    print(f"  耗时: {elapsed:.0f} 秒")
    print(f"  总段数: {len(AGENTS)*3} | 成功: {total_ok} | 失败: {total_fail}")
    if total_ok + total_fail > 0:
        print(f"  成功率: {total_ok/(len(AGENTS)*3)*100:.0f}%")
    print()
    for name in AGENTS:
        results = all_results[name]
        ok = sum(1 for r in results if r['success'])
        chars = sum(len(r['answer']) for r in results)
        print(f"  {name}: {ok}/3 OK, {chars} 字符总计")
    print(f"\n  输出目录: {notes_dir}/")
    print("=" * 60)
    return all_results

if __name__ == "__main__":
    if len(sys.argv) > 1 and sys.argv[1] == "--list":
        print_header()
        print_agents_table()
        for name, info in AGENTS.items():
            role_line = info['role'].split('\n')[0]
            print(f"[{name}] {info['title']}")
            print(f"  Role: {role_line}")
            goal_line = info['goal'].split('\n')[0]
            print(f"  Goal: {goal_line}")
            print()
    elif len(sys.argv) > 1 and sys.argv[1] in AGENTS:
        name = sys.argv[1]
        info = AGENTS[name]
        print(f"\n{info['title']} -> {info['target']}\n")
        info['run']()
    else:
        run_all()
