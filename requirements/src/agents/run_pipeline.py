"""
 run_pipeline.py -- 全流程编排器
 完整执行需求工程流水线，处理 A2↔A1 和 A5↔A1/A2 的回退循环

 流程（按流程图）:
   A1(访谈) → A2(质量分析) ←──┐
                ├─ 不通过 → A1(回退) ──┘
                └─ 通过 → A3(建模) → A4(SRS) → A5(验证) ←──┐
                                              ├─ 获取类问题 → A1 ──┐
                                              ├─ 分析类问题 → A2 ──┤
                                              └─ 通过 → CCB(人工) → A6(基线)

 用法:
   python src/run_pipeline.py                 # 全流程（含A1访谈）
   python src/run_pipeline.py --from-a2       # 从A2开始（A1已有需求）
   python src/run_pipeline.py --max-iter 3    # 最大回退迭代次数
"""
import sys, os, time, json

if sys.platform == "win32":
    try: sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    except: pass

PROJECT_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, PROJECT_ROOT)

from src.agents.feedback import (KB_ROOT, read_a2_feedback, read_a5_feedback,
                      clear_a2_feedback, clear_a5_feedback, STAKEHOLDERS)


def banner(title):
    print("\n" + "█" * 60)
    print("█  " + title)
    print("█" * 60)


# ============================================================
# 各阶段调用
# ============================================================
def run_a1_all():
    """运行5个A1涉众访谈"""
    banner("阶段一：A1 涉众需求获取")
    from src.agents.crewai_agent_库管 import run as run1
    from src.agents.crewai_agent_业务员 import run as run2
    from src.agents.crewai_agent_采购 import run as run3
    from src.agents.crewai_agent_财务 import run as run4
    from src.agents.crewai_agent_老板 import run as run5
    for name, fn in [("库管", run1), ("业务员", run2), ("采购", run3), ("财务", run4), ("老板", run5)]:
        print(f"\n>>> 访谈 {name} ...")
        fn()


def run_a2_loop(max_iter):
    """A2质量分析循环（不通过则回退A1，直到通过或达上限）"""
    from src.agents import crewai_agent_a2
    from src.agents import crewai_agent_a1_rollback

    for iteration in range(1, max_iter + 1):
        banner(f"阶段二子阶段1：A2 需求质量分析（第{iteration}轮）")
        result = crewai_agent_a2.run(iteration=iteration)

        if result.get("overall_pass"):
            print(f"\n[流程] A2第{iteration}轮全部通过 -> 进入A3建模")
            return True, iteration

        # 不通过 -> 回退A1
        banner(f"回退：A1 重新获取不通过涉众的需求（第{iteration}轮）")
        failed = result.get("failed", {})
        print(f"[流程] 需回退涉众: {', '.join(failed.keys())}")
        print(f"[流程] 已生成结构化反馈，A1据此重新提问...")
        crewai_agent_a1_rollback.run_rollback()
        print(f"[流程] A1回退完成，重新运行A2检测...")

    print(f"\n[流程] A2达到最大迭代次数({max_iter})仍未通过")
    return False, max_iter


def run_a3():
    banner("阶段二子阶段2：A3 UML建模")
    from src.agents.crewai_agent_a3 import run
    run()


def run_a4():
    banner("阶段二子阶段3：A4 SRS生成")
    from src.agents.crewai_agent_a4 import run
    run()


def run_a5_loop(max_iter, a2_iter_start=1):
    """A5验证循环（获取类→A1重新获取；分析类→A2重新分析）"""
    from src.agents import crewai_agent_a5

    for iteration in range(1, max_iter + 1):
        banner(f"阶段三子阶段1：A5 需求验证（第{iteration}轮）")
        result = crewai_agent_a5.run(iteration=iteration)

        if result.get("overall_pass"):
            print(f"\n[流程] A5第{iteration}轮验证通过 -> 等待CCB确认")
            return True, iteration

        problem_type = result.get("problem_type")
        target = result.get("target_stage")
        print(f"\n[流程] A5验证不通过，问题类型={problem_type}，回退至{target}")

        if problem_type == "acquisition":
            # 获取类问题 -> 回退A1 -> 重跑A2 -> 重跑A3 -> 重跑A4 -> 重跑A5
            banner("回退：A1（获取类问题）")
            from src.agents import crewai_agent_a1_rollback
            # A5的获取类问题需要转成A2反馈格式给A1
            # 简化：直接重新访谈所有涉众（或针对性）
            print("[流程] 获取类问题，重新运行A1全量访谈...")
            run_a1_all()
            print("[流程] 重新运行A2...")
            ok, _ = run_a2_loop(max_iter)
            if not ok:
                return False, iteration
            run_a3()
            run_a4()
        elif problem_type == "analysis":
            # 分析类问题 -> 回退A2重分析 -> 重跑A3 -> 重跑A4 -> 重跑A5
            banner("回退：A2（分析类问题）")
            print("[流程] 分析类问题，重新运行A2-A4...")
            ok, _ = run_a2_loop(max_iter)
            if not ok:
                return False, iteration
            run_a3()
            run_a4()
        else:
            print(f"[流程] 未知问题类型，默认回退A2")
            ok, _ = run_a2_loop(max_iter)
            if not ok:
                return False, iteration
            run_a3()
            run_a4()

    print(f"\n[流程] A5达到最大迭代次数({max_iter})仍未通过")
    return False, max_iter


def wait_ccb():
    """CCB人工确认"""
    banner("阶段三子阶段2：CCB 人工确认")
    from src.agents import crewai_agent_a6

    print("A5验证已通过，等待CCB人工确认。")
    print("操作方式：")
    print("  1. 检查 wiki/baselines/BL-20260622-01/A5_需求验证报告.md")
    print("  2. 修改 wiki/feedback/A5_ccb_status.json 的 ccb_decision='approved'")
    print("     （或通过Web控制台点击「CCB通过」）")
    print()

    # 自动模式：直接批准（演示用）
    ccb_path = os.path.join(KB_ROOT, "wiki", "feedback", "A5_ccb_status.json")
    os.makedirs(os.path.dirname(ccb_path), exist_ok=True)
    auto = "--auto-approve" in sys.argv
    if auto:
        print("[CCB] 自动批准模式")
        status = {"verified": True, "awaiting_ccb": False, "ccb_decision": "approved",
                  "decided_at": time.strftime('%Y-%m-%d %H:%M:%S')}
        with open(ccb_path, 'w', encoding='utf-8') as f:
            json.dump(status, f, ensure_ascii=False, indent=2)
        return True

    # 检查是否已批准
    for _ in range(60):
        if os.path.exists(ccb_path):
            with open(ccb_path, 'r', encoding='utf-8') as f:
                st = json.load(f)
            if st.get("ccb_decision") == "approved":
                print("[CCB] 已确认通过")
                return True
        time.sleep(5)
    print("[CCB] 等待超时")
    return False


def run_a6():
    banner("阶段四：A6 基线创立")
    from src.agents import crewai_agent_a6
    result = crewai_agent_a6.run()
    return result


# ============================================================
# 主流程
# ============================================================
def main():
    max_iter = 3
    for i, a in enumerate(sys.argv):
        if a == "--max-iter" and i + 1 < len(sys.argv):
            max_iter = int(sys.argv[i + 1])

    start_from_a2 = "--from-a2" in sys.argv

    banner("需求工程全流程流水线")
    print(f"项目: 农资化肥经销管理系统（选题04）")
    print(f"知识库: {KB_ROOT}")
    print(f"最大回退迭代: {max_iter}")
    print(f"起点: {'A2（A1已有需求）' if start_from_a2 else 'A1（全流程）'}")

    # 阶段一：A1
    if not start_from_a2:
        run_a1_all()
    else:
        print("\n[流程] 跳过A1，从A2开始（假设A1已有需求记录）")

    # 阶段二：A2-A4
    ok, _ = run_a2_loop(max_iter)
    if not ok:
        banner("流水线终止：A2未通过")
        return
    run_a3()
    run_a4()

    # 阶段三：A5 + CCB
    ok, _ = run_a5_loop(max_iter)
    if not ok:
        banner("流水线终止：A5未通过")
        return
    if not wait_ccb():
        banner("流水线终止：CCB未通过")
        return

    # 阶段四：A6
    result = run_a6()
    if result and result.get("status") == "done":
        banner("全流程完成")
        print(f"基线已创立: {result.get('baseline')}")
        print(f"目录: {result.get('dir')}")
    else:
        banner("A6未完成")
        print(result)


if __name__ == "__main__":
    main()
