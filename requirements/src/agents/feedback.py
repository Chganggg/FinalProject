"""
 feedback.py -- A2/A5 与 A1 之间的回退反馈契约
 统一定义回退反馈的数据结构、读写、流转规则
"""
import os, json

KB_ROOT = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))), "knowledge_base")
FEEDBACK_DIR = os.path.join(KB_ROOT, "wiki", "feedback")
os.makedirs(FEEDBACK_DIR, exist_ok=True)

# 回退反馈文件路径
A2_FEEDBACK_FILE = os.path.join(FEEDBACK_DIR, "A2_rollback_feedback.json")
A5_FEEDBACK_FILE = os.path.join(FEEDBACK_DIR, "A5_rollback_feedback.json")

STAKEHOLDERS = ['库管', '业务员', '采购', '财务', '老板']


def write_a2_feedback(passed, failed, overall_pass, iteration=1):
    """写A2回退反馈

    Args:
        passed: list[str] 通过的涉众
        failed: dict {涉众: [{type,desc,source,suggestion}]} 有问题的涉众及问题
        overall_pass: bool 整体是否通过
        iteration: int 第几轮迭代
    """
    feedback = {
        "stage": "A2",
        "iteration": iteration,
        "overall_pass": overall_pass,
        "passed_stakeholders": passed,
        "failed_stakeholders": failed,
        "summary": (
            f"第{iteration}轮分析：{len(passed)}个涉众通过，"
            f"{len(failed)}个涉众需回退A1重新获取"
            if not overall_pass else
            f"第{iteration}轮分析：全部{len(passed)}个涉众通过，进入A3建模"
        ),
        "next_stage": "A3" if overall_pass else "A1_rollback",
    }
    with open(A2_FEEDBACK_FILE, 'w', encoding='utf-8') as f:
        json.dump(feedback, f, ensure_ascii=False, indent=2)
    return feedback


def read_a2_feedback():
    """读取A2回退反馈（供A1使用）"""
    if not os.path.exists(A2_FEEDBACK_FILE):
        return None
    with open(A2_FEEDBACK_FILE, 'r', encoding='utf-8') as f:
        return json.load(f)


def clear_a2_feedback():
    """A2通过后清空反馈"""
    if os.path.exists(A2_FEEDBACK_FILE):
        os.remove(A2_FEEDBACK_FILE)


def write_a5_feedback(overall_pass, problem_type, problems, target_stage, iteration=1):
    """写A5回退反馈

    Args:
        overall_pass: bool
        problem_type: "acquisition"(获取类->A1) / "analysis"(分析类->A2) / None(pass)
        problems: list[{type,desc,suggestion}]
        target_stage: "A6" / "A1" / "A2"
        iteration: int
    """
    feedback = {
        "stage": "A5",
        "iteration": iteration,
        "overall_pass": overall_pass,
        "problem_type": problem_type,
        "problems": problems,
        "target_stage": target_stage,
        "summary": (
            f"第{iteration}轮验证通过 -> CCB确认 -> A6基线" if overall_pass else
            f"第{iteration}轮验证不通过，问题类型={problem_type} -> 回退至{target_stage}"
        ),
    }
    with open(A5_FEEDBACK_FILE, 'w', encoding='utf-8') as f:
        json.dump(feedback, f, ensure_ascii=False, indent=2)
    return feedback


def read_a5_feedback():
    if not os.path.exists(A5_FEEDBACK_FILE):
        return None
    with open(A5_FEEDBACK_FILE, 'r', encoding='utf-8') as f:
        return json.load(f)


def clear_a5_feedback():
    if os.path.exists(A5_FEEDBACK_FILE):
        os.remove(A5_FEEDBACK_FILE)
