# 需求工程多智能体系统

> 《高级软件设计实践》课程项目 —— 基于 CrewAI 多智能体框架的自动化软件需求工程系统。
> 通过 A1–A6 六阶段智能体协作，完成从利益相关方访谈、需求质量分析、建模、SRS 文档生成、
> 需求验证到需求基线确立的完整需求工程流程。

## ✨ 特性

- **多智能体协作**：基于 CrewAI，A1–A6 各司其职
- **多角色访谈（A1）**：覆盖 库管 / 业务员 / 采购 / 财务 / 老板 五类利益相关方
- **六维质量分析（A2）**：模糊 / 不一致 / 矛盾 / 冲突 / 不准确 / 不可行
- **自动建模（A3）**：生成 UML 用例图 / 活动图 / 时序图
- **SRS 文档生成（A4）**：遵循 IEEE 830 规范
- **需求验证（A5）**：四类材料交叉验证
- **需求基线（A6）**：CCB 审批后确立正式基线并生成 RTM
- 提供 **Web 控制台** 与 **CLI**（可被 Java Spring Boot 后端通过 subprocess 调用）

## 🧱 技术栈

| 层 | 技术 |
|---|---|
| 多智能体框架 | CrewAI |
| 大模型 | DeepSeek（OpenAI 兼容接口） |
| Web 控制台 | Flask |
| 后端（规划中） | Java Spring Boot（`java-backend/`） |
| 语言 | Python 3.9+ |

## 📁 目录结构

```
FinalProject/
├── src/
│   ├── bootstrap.py                 # .env 加载器（入口自动 import）
│   ├── agents/                      # 全部 CrewAI 智能体
│   │   ├── crewai_agent_a1~a6.py        # 六阶段流程智能体
│   │   ├── crewai_agent_{库管,业务员,采购,财务,老板}.py   # A1 角色
│   │   ├── cli.py                      # CLI 包装器（供 Java 调用）
│   │   ├── feedback.py                 # A1↔A2 反馈契约
│   │   └── runner.py / run_pipeline.py / run_baseline.py
│   └── web/
│       ├── app.py                      # Flask Web 控制台
│       └── templates/
├── knowledge_base/                  # 领域知识库（访谈记录 / wiki / 基线）
├── scripts/                         # 构建 / 生成脚本
├── docs/                            # 文档
├── java-backend/                    # Java 后端（规划中）
├── .env.example                     # 环境变量示例
└── .gitignore
```

## 🚀 快速开始

### 1. 安装依赖

```bash
pip install crewai flask openai
```

### 2. 配置 API Key（重要）

代码**不硬编码任何密钥**，统一从环境变量 `DEEPSEEK_API_KEY` 读取：

```bash
# 复制示例文件，并填入你自己的 DeepSeek API Key
cp .env.example .env
# 编辑 .env，把 your-deepseek-api-key-here 替换为真实 key
```

> `.env` 已被 `.gitignore` 忽略，**不会被提交**。
> 入口（`app.py` / `cli.py`）通过 `src/bootstrap.py` 自动加载 `.env`，无需手动 `export`。
> 若直接运行单个 agent 脚本（不经入口），请先在终端设置环境变量，或在脚本顶部 `import src.bootstrap`。

### 3. 运行

**Web 控制台：**

```bash
python src/web/app.py
# 浏览器打开 http://127.0.0.1:5002
```

**CLI（也可被 Java 后端调用）：**

```bash
python src/agents/cli.py run_a1 库管        # 运行 A1 访谈（指定利益相关方）
python src/agents/cli.py run_stage A2       # 运行 A2 质量分析
python src/agents/cli.py run_stage A4       # 生成 SRS 文档
```

## 🔐 安全说明

- 所有 API Key 通过 `.env` 注入，**严禁硬编码**进代码或提交到仓库。
- 本仓库启用 GitHub Push Protection，含密钥的推送会被自动拦截。

## 📄 流程

```
A1 多角色访谈 ──▶ A2 六维质量分析 ──▶ A3 UML 建模
  (库管/业务员/        ↑ 回退反馈           │
   采购/财务/老板)      │                    ▼
                      ┌─ A4 SRS 文档生成 (IEEE 830)
                      │     │
                      │     ▼
                      └─ A5 需求验证 ──▶ A6 需求基线 (CCB + RTM)
```

## 📜 License

课程作业，仅供学习交流。
