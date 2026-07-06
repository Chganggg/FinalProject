import { workflow, node, trigger, sticky, newCredential, expr } from '@n8n/workflow-sdk';

const start = trigger({
  type: 'n8n-nodes-base.manualTrigger',
  version: 1,
  config: { name: '手动触发' },
  output: [{}],
});

const roleConfig = node({
  type: 'n8n-nodes-base.code',
  version: 2,
  config: {
    name: '角色配置（5个利益相关方）',
    parameters: {
      mode: 'runOnceForAllItems',
      language: 'javaScript',
      jsCode: `const roles = [
  { stakeholder: "库管", ROLE: "资深仓库管理领域需求分析师，10年WMS需求分析经验。精通入库验收、出库拣货、库存盘点、效期管理、库位规划、安全管控。对化肥仓库特殊性有深入理解：怕潮、有保质期、品种多、季节性波动大。擅长设计结构化访谈问题，追问到量化业务规则。", GOAL: "从库管处获取化肥仓库管理完整需求。覆盖入库管理、出库管理(FIFO)、库存盘点、效期预警、库位管理、安全管理、报表需求、跨部门协作(采购/销售/财务)、权限管理、PDA操作、核心痛点。", BACKSTORY: "12年仓储系统需求分析。农资化肥仓库独特挑战：怕潮、有保质期。过去教训：库管说「要盘点」实际要「日盘+月盘+临盘+差异审批」四层。库管说「要效期提醒」实际要「90天促销清单+30天红色锁定+PDA弹窗」三级联动。方法论：每个领域追问三层直到量化。" },
  { stakeholder: "业务员", ROLE: "资深销售业务领域需求分析师，8年CRM系统需求分析经验。精通客户开发、订单管理、价格策略、促销活动、回款催收、绩效统计。深刻理解农资销售特殊性：赊销占比高(80%+)、价格体系复杂(一人一价)、80%场景在田间地头。擅长从一线抱怨中挖掘可量化的真实需求。", GOAL: "从业务员处获取化肥销售管理完整需求。覆盖客户管理、销售开单、价格策略、促销活动、退货处理、对账收款、业绩统计、客户回访、移动办公、跨部门协作(库管/财务)、信用管控、核心痛点。", BACKSTORY: "6年农资销售系统需求分析。两大挑战：赊销占比80%+、一人一价。过去教训：业务员说「系统要简单」实际要「下单<=3步+查库存<=2秒+不切APP」。方法论：每个功能追问到可测量的操作步骤和时间指标。" },
  { stakeholder: "采购", ROLE: "资深采购供应链领域需求分析师，10年SRM系统需求分析经验。精通供应商全生命周期管理、采购计划制定、合同管理、成本分析、绩效评估。深刻理解农资采购特殊性：以农时定节奏、价格波动剧烈、需提前30-45天锁单。擅长追问「你用这个数据做什么决策」。", GOAL: "从采购专员处获取化肥采购管理完整需求。覆盖供应商管理、采购计划(农时规律)、订单合同(分批入库)、入库跟踪、质检联动、退货处理、绩效评估、成本分析、跨部门协作(库管/财务)、价格波动应对、核心痛点。", BACKSTORY: "10年采购系统需求分析。农资特色：以农时定节奏+价格波动剧烈。过去教训：采购员说「查历史价格」实际要「12月趋势图+同品比价+异动预警+关联指数」。方法论：追问「用这个数据做什么决策」来设计辅助决策系统。" },
  { stakeholder: "财务", ROLE: "资深财务系统领域需求分析师，10年ERP财务模块需求分析经验。精通应收应付、发票税务、成本核算(移动加权平均/先进先出)、利润分析、财务报表。对农资特殊财税深入研究：多税率(13%/9%/6%/免税)、农资补贴台账、季节性赊销账期管理。擅长从财务合规焦虑中挖掘风险点和效率瓶颈。", GOAL: "从财务专员处获取化肥经销财务管理完整需求。覆盖应收管理、发票税务、批次成本核算、利润分析、补贴台账、财务报表、审批流程、跨部门协作(采购/销售/库管)、信用管控、农资特殊财务、核心痛点。", BACKSTORY: "10年ERP财务需求分析。农资财务三特：季节性赊销账期跨半年+多税率同单处理+补贴台账审计严。过去教训：财务说「要报表」实际要「用报表做风险控制和决策」。方法论：从合规焦虑中追问风险点和效率指标。" },
  { stakeholder: "老板", ROLE: "资深企业经营领域需求分析师，12年BI和管理驾驶舱需求分析经验。精通经营数据可视化、利润穿透分析、库存资金占用监控、绩效管理、风险预警体系。理解企业主核心关切：不是功能多全，而是「打开手机就看到此刻真实状况」。擅长用决策场景引导需求。", GOAL: "从老板处获取经营决策管理完整需求。覆盖经营看板(驾驶舱)、利润监控、销售趋势(同比环比)、库存周转、客户分析(ABC分级)、绩效管理(多维排名)、风险预警(赊销管控)、远程管理、决策支持、核心痛点。", BACKSTORY: "12年管理驾驶舱需求分析。农资老板三焦虑：钱去哪了(利润被库存/应收吞噬)+客户去哪了(流失无预警)+风险在哪(赊销额度和坏账看不见)。过去教训：老板说「看利润」实际要「每单毛利+客户贡献+产品分层+资金效率」四维穿透。方法论：每个需求追溯到「拿到数据后做什么决策」。" }
];
return roles.map(r => ({ json: r }));`,
    },
  },
  output: [{ stakeholder: '库管', ROLE: '仓库管理分析师', GOAL: '...', BACKSTORY: '...' }],
});

const deepseekHttp = node({
  type: 'n8n-nodes-base.httpRequest',
  version: 4.4,
  config: {
    name: 'DeepSeek 生成访谈问题',
    parameters: {
      method: 'POST',
      url: 'https://api.deepseek.com/v1/chat/completions',
      authentication: 'genericCredentialType',
      genericAuthType: 'httpBearerAuth',
      sendBody: true,
      contentType: 'json',
      specifyBody: 'json',
      jsonBody: {
        model: 'deepseek-chat',
        temperature: 0.8,
        max_tokens: 2000,
        messages: [
          { role: 'system', content: '你是一位专业的需求分析师，擅长设计精准的访谈问题。请严格按照要求的格式输出。' },
          { role: 'user', content: expr('你是一位专业的需求分析师。请基于以下角色定位，为访谈「{{ $json.stakeholder }}」生成10个精准的访谈问题。\n\n【你的角色】{{ $json.ROLE }}\n\n【访谈目标】{{ $json.GOAL }}\n\n【你的经验背景】{{ $json.BACKSTORY }}\n\n【访谈对象】{{ $json.stakeholder }}\n\n要求：\n1. 每个问题只聚焦一个具体主题，不要合并多个不相关的子问题\n2. 问题要具体、可量化，避免模糊表述\n3. 覆盖该涉众的全部职责领域\n4. 包含跨部门协作的接口需求\n5. 包含日常痛点和改进期望\n6. 问题之间不要重复\n\n请严格按以下格式输出，每行一个问题：\nQ1: (问题内容)\nQ2: (问题内容)\n...\nQ10: (问题内容)') },
        ],
      },
      options: { response: { response: { responseFormat: 'json' } } },
    },
    credentials: { httpBearerAuth: newCredential('DeepSeek API Key') },
    retryOnFail: true,
    maxTries: 3,
    waitBetweenTries: 2000,
  },
  output: [{ choices: [{ message: { content: 'Q1: 问题一\nQ2: 问题二' } }] }],
});

const parseQuestions = node({
  type: 'n8n-nodes-base.code',
  version: 2,
  config: {
    name: '解析问题为Q数组',
    parameters: {
      mode: 'runOnceForEachItem',
      language: 'javaScript',
      jsCode: `const item = $input.item;
const c = item.json.choices;
const content = c && c[0] && c[0].message ? c[0].message.content : (item.json.content || '');
const questions = [];
for (const line of String(content).split('\\n')) {
  const s = line.trim();
  if (!s) continue;
  const m = s.match(/(?:Q\\d+[.:]\\s*|\\d+[.)]\\s*)/);
  if (m) {
    const q = s.slice(m.index + m[0].length).trim();
    if (q.length > 8) questions.push(q);
  }
}
item.json.questions = questions.slice(0, 10);
return item;`,
    },
  },
  output: [{ stakeholder: '库管', questions: ['问题一', '问题二'] }],
});

const splitQuestions = node({
  type: 'n8n-nodes-base.splitOut',
  version: 1,
  config: {
    name: '展开成问题项',
    parameters: {
      fieldToSplitOut: 'questions',
      include: 'selectedOtherFields',
      fieldsToInclude: 'stakeholder',
      options: { destinationFieldName: 'question' },
    },
  },
  output: [{ stakeholder: '库管', question: '问题一' }],
});

const stakeholderHttp = node({
  type: 'n8n-nodes-base.httpRequest',
  version: 4.4,
  config: {
    name: '向涉众平台提问',
    parameters: {
      method: 'POST',
      url: 'https://210.34.148.101:5000/api/chat',
      authentication: 'none',
      sendBody: true,
      contentType: 'json',
      specifyBody: 'json',
      jsonBody: {
        project_id: '04',
        stakeholder: expr('{{ $json.stakeholder }}'),
        phase: 'v2',
        question: expr('{{ $json.question }}'),
      },
      options: {
        allowUnauthorizedCerts: true,
        timeout: 120000,
        response: { response: { responseFormat: 'json' } },
      },
    },
    retryOnFail: true,
    maxTries: 5,
    waitBetweenTries: 2000,
  },
  output: [{ stakeholder: '库管', question: '问题一', answer: '涉众的回答内容...' }],
});

const aggregateMd = node({
  type: 'n8n-nodes-base.code',
  version: 2,
  config: {
    name: '按角色聚合生成markdown',
    parameters: {
      mode: 'runOnceForAllItems',
      language: 'javaScript',
      jsCode: `const items = $input.all();
const groups = {};
for (const it of items) {
  const sh = it.json.stakeholder || '未知';
  if (!groups[sh]) groups[sh] = [];
  groups[sh].push({ q: it.json.question, a: it.json.answer || '' });
}
const today = $now.toFormat('yyyyMMdd');
const order = ['库管','业务员','采购','财务','老板'];
const out = [];
for (const sh of order) {
  const list = groups[sh] || [];
  const lines = [];
  lines.push('# ' + sh + ' -- 需求获取记录（n8n 工作流1）');
  lines.push('');
  lines.push('## 访谈者信息');
  lines.push('- 问题生成: DeepSeek API 根据 Role/Goal/Backstory 动态生成');
  lines.push('- 涉众回答: 涉众对话平台 https://210.34.148.101:5000/project/04');
  lines.push('- 访谈时间: ' + today);
  lines.push('- 问题数: ' + list.length);
  lines.push('');
  lines.push('---');
  lines.push('');
  lines.push('## DeepSeek 生成的访谈问题');
  lines.push('');
  list.forEach((r, i) => lines.push((i + 1) + '. ' + r.q));
  lines.push('');
  lines.push('---');
  lines.push('');
  lines.push('## 涉众回答');
  lines.push('');
  list.forEach((r, i) => {
    lines.push('### Q' + (i + 1) + ': ' + r.q);
    lines.push('');
    lines.push(r.a);
    lines.push('');
    lines.push('---');
    lines.push('');
  });
  out.push({ json: { stakeholder: sh, filename: sh + '-' + today + '-需求记录-n8n.md', markdown: lines.join('\\n') } });
}
return out;`,
    },
  },
  output: [{ stakeholder: '库管', filename: '库管-20260626-需求记录-n8n.md', markdown: '# 库管...' }],
});

const toBinary = node({
  type: 'n8n-nodes-base.code',
  version: 2,
  config: {
    name: 'markdown转binary',
    parameters: {
      mode: 'runOnceForEachItem',
      language: 'javaScript',
      jsCode: `const item = $input.item;
item.binary = { data: { data: Buffer.from(item.json.markdown, 'utf-8'), mimeType: 'text/markdown', fileName: item.json.filename } };
return item;`,
    },
  },
  output: [{ stakeholder: '库管', filename: '库管-20260626-需求记录-n8n.md', markdown: '# 库管...' }],
});

const writeFile = node({
  type: 'n8n-nodes-base.readWriteFile',
  version: 1.1,
  config: {
    name: '写入需求记录到本地',
    parameters: {
      operation: 'write',
      fileName: expr('c:/Users/26851/Desktop/FinalProject/knowledge_base/raw/notes/{{ $json.filename }}'),
      dataPropertyName: 'data',
    },
  },
  output: [{ fileName: '库管-20260626-需求记录-n8n.md' }],
});

const overviewSticky = sticky(`# A1 需求获取（工作流1）
复刻 Python+CrewAI 的 A1 流程：DeepSeek 按 ROLE/GOAL/BACKSTORY 为每个角色生成 10 个访谈问题 → 逐题 POST 涉众平台 → 汇编 5 份需求记录到 knowledge_base/raw/notes/。
运行前请配置：① DeepSeek Bearer 凭证；② 确认 n8n 可访问涉众平台内网地址 210.34.148.101。`, [start, roleConfig], { color: 4 });

const deepseekSticky = sticky(`## DeepSeek 配置
- 凭证：httpBearerAuth（Authorization: Bearer <DEEPSEEK_API_KEY>），首次运行前在凭证管理新建。
- 模型：默认 deepseek-chat；如你的 DeepSeek 账号用别的 id（如源码的 deepseek-v4-flash），在此节点修改。
- 失败自动重试 3 次（对应原 Python 实现）。`, [deepseekHttp], { color: 5 });

const stakeholderSticky = sticky(`## 涉众平台
- 已开启 allowUnauthorizedCerts（自签名证书，对应原代码 ssl.CERT_NONE）。
- 请求体：project_id=04, phase=v2, stakeholder/question 自动带入。
- 每题重试 5 次、间隔 2 秒；需 n8n 所在网络可访问 210.34.148.101。`, [stakeholderHttp], { color: 5 });

const fileSticky = sticky(`## 写入本地
- 路径前缀按本项目硬编码，若 n8n 工作目录不同，请改此节点的 fileName 表达式。
- 文件名：{角色}-{YYYYMMDD}-需求记录-n8n.md，每次运行覆盖当天文件。`, [writeFile], { color: 3 });

export default workflow('a1-requirement-elicitation', 'A1 需求获取 - 多角色访谈')
  .add(start)
  .to(roleConfig)
  .to(deepseekHttp)
  .to(parseQuestions)
  .to(splitQuestions)
  .to(stakeholderHttp)
  .to(aggregateMd)
  .to(toBinary)
  .to(writeFile)
  .add(overviewSticky)
  .add(deepseekSticky)
  .add(stakeholderSticky)
  .add(fileSticky);
