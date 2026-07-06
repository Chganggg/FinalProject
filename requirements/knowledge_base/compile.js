/**
 * =========================================================================
 *  compile.js -- Obsidian 知识库编译验证脚本
 *  农资化肥经销管理系统（选题04）
 *
 *  Karpathy 四层架构:
 *    Layer 1: raw/notes/           -- 原始需求对话记录（10个文件）
 *    Layer 2: wiki/summaries/      -- UML建模产物（PlantUML + SVG）
 *    Layer 3: wiki/baselines/      -- 基线文档（双基线：BL-20260605-01 / BL-20260622-01）
 *    Layer 4: compile.js            -- 知识库编译、验证、索引生成
 *
 *  用法: node compile.js
 * =========================================================================
 */
const fs = require('fs');
const path = require('path');

const ROOT = __dirname;

// ---- Baseline specs ----
const BASELINE_SPECS = {
  'BL-20260605-01': {
    version: 'v1',
    label: '第一轮-原始陈述',
    required: ['README.md', 'SRS-初稿.md', '需求清单.md', '溯源矩阵.md',
               'A2_需求质量分析报告.md', 'A5_需求验证报告.md'],
    uml: false,
  },
  'BL-20260622-01': {
    version: 'v2',
    label: '第二轮-第二次描述',
    required: ['README.md', 'SRS-正式版.md', '需求清单.md', '溯源矩阵.md',
               'A2_需求质量分析报告.md', 'A5_需求验证报告.md'],
    optional: ['需求差异-BL20260605-01-BL20260622-01.md'],
    uml: true,
  },
};

const STAKEHOLDERS = ['库管', '业务员', '采购', '财务', '老板'];

// ---- Helpers ----
function exists(fp) { return fs.existsSync(fp); }
function size(fp) { try { return fs.statSync(fp).size; } catch { return 0; } }
function kb(fp) { return (size(fp) / 1024).toFixed(1) + 'KB'; }
function ok(fp) { return exists(fp) && size(fp) > 100; }

let totalPass = 0, totalFail = 0;

function check(label, fp) {
  const pass = ok(fp);
  if (pass) totalPass++; else totalFail++;
  console.log(`  ${pass ? '[OK]' : '[FAIL]'} ${label}: ${fp} ${pass ? kb(fp) : '(missing/empty)'}`);
  return pass;
}

function section(title) {
  console.log(`\n${'='.repeat(60)}`);
  console.log(`  ${title}`);
  console.log(`${'='.repeat(60)}`);
}

// ============================================================
// Layer 1: raw/notes/
// ============================================================
section('Layer 1: raw/notes/ (原始需求记录)');
for (const role of STAKEHOLDERS) {
  for (const [suffix, label] of [['-20260605-需求记录-v1','v1'],['-20260622-需求记录-v2','v2']]) {
    check(`${role} ${label}`, path.join(ROOT, 'raw', 'notes', `${role}${suffix}.md`));
  }
}
console.log(`  -> ${totalPass} passed, ${totalFail} failed (Layer 1)`);

// ============================================================
// Layer 2: wiki/summaries/
// ============================================================
const l1Pass = totalPass, l1Fail = totalFail;
totalPass = 0; totalFail = 0;
section('Layer 2: wiki/summaries/ (UML建模产物)');
let umlCount = 0;
const summariesDir = path.join(ROOT, 'wiki', 'summaries');
if (exists(summariesDir)) {
  for (const fn of fs.readdirSync(summariesDir)) {
    if (fn.endsWith('.puml') || fn.endsWith('.svg') || fn === 'UML_README.md') {
      umlCount++;
      check(`UML: ${fn}`, path.join(summariesDir, fn));
    }
  }
}
if (umlCount === 0) {
  console.log('  [INFO] UML models expected in wiki/summaries/ (run A3 to generate)');
}
console.log(`  -> ${totalPass} passed, ${totalFail} failed (Layer 2)`);

// ============================================================
// Layer 3: wiki/baselines/
// ============================================================
const l2Pass = totalPass, l2Fail = totalFail;
totalPass = 0; totalFail = 0;
section('Layer 3: wiki/baselines/ (基线文档)');

for (const [bl, spec] of Object.entries(BASELINE_SPECS)) {
  console.log(`\n  ${bl}/ (${spec.version} - ${spec.label})`);
  const baseDir = path.join(ROOT, 'wiki', 'baselines', bl);

  if (!exists(baseDir)) {
    console.log(`  [FAIL] Baseline directory missing: ${bl}/`);
    totalFail += spec.required.length;
    continue;
  }

  for (const fn of spec.required) {
    const fp = path.join(baseDir, fn);
    check(`  ${fn}`, fp);
  }

  if (spec.optional) {
    for (const fn of spec.optional) {
      const fp = path.join(baseDir, fn);
      if (exists(fp)) {
        check(`  [OPT] ${fn}`, fp);
      } else {
        console.log(`  [INFO] Optional file not found: ${fn}`);
      }
    }
  }

  // Check UML model dir inside baseline
  if (spec.uml) {
    const umlDir = path.join(baseDir, 'UML模型');
    if (exists(umlDir)) {
      console.log(`  [OK] UML模型/ (${fs.readdirSync(umlDir).filter(f=>!f.startsWith('.')).length} files)`);
    } else {
      console.log(`  [WARN] UML模型/ directory missing (optional)`);
    }
  }

  // Check legacy UML at old location
  if (!spec.uml) {
    const umlDir = path.join(baseDir, 'UML模型');
    if (exists(umlDir)) {
      console.log(`  [OK] UML模型/ (present)`);
    }
  }

  // Also check for older existing files that were manually created
  for (const fn of fs.readdirSync(baseDir)) {
    if (!fn.startsWith('.') && !spec.required.includes(fn) &&
        !(spec.optional||[]).includes(fn) && fn !== 'UML模型' &&
        fn !== 'adr' && fn !== 'agents' && fn !== 'style' && fn !== 'module' &&
        fn !== 'topology' && fn !== 'constraint' && fn !== 'oas' &&
        fn !== 'change' && fn !== 'report') {
      const fp = path.join(baseDir, fn);
      if (fs.statSync(fp).isFile()) {
        console.log(`  [EXTRA] ${fn} (${kb(fp)})`);
      }
    }
  }
}

const l3Pass = totalPass, l3Fail = totalFail;
console.log(`\n  -> ${l3Pass} passed, ${l3Fail} failed (Layer 3)`);

// ============================================================
// Layer 4: compile.js + .obsidian + 知识库首页
// ============================================================
section('Layer 4: compile.js + Obsidian 配置');
check('compile.js', path.join(ROOT, 'compile.js'));
check('.obsidian/app.json', path.join(ROOT, '.obsidian', 'app.json'));
check('.obsidian/graph.json', path.join(ROOT, '.obsidian', 'graph.json'));
check('知识库首页.md', path.join(ROOT, '知识库首页.md'));
const l4Pass = totalPass, l4Fail = totalFail;

// ============================================================
// Final Report
// ============================================================
section('COMPILATION REPORT');
const all = l1Pass + l2Pass + l3Pass + l4Pass;
const allF = l1Fail + l2Fail + l3Fail + l4Fail;
console.log(`  Layer 1 (raw):       ${l1Pass} passed, ${l1Fail} failed`);
console.log(`  Layer 2 (summaries): ${l2Pass} passed, ${l2Fail} failed`);
console.log(`  Layer 3 (baselines): ${l3Pass} passed, ${l3Fail} failed`);
console.log(`  Layer 4 (compile):   ${l4Pass} passed, ${l4Fail} failed`);
console.log(`  ─────────────────────────────`);
console.log(`  Total:               ${all} passed, ${allF} failed`);

const allPassed = allF === 0;
console.log(`\n  Overall: ${allPassed ? 'ALL CHECKS PASSED' : 'SOME CHECKS FAILED'}`);

// Generate index
if (allPassed) {
  const idx = {
    project: '农资化肥经销管理系统',
    project_id: '04',
    generated: new Date().toISOString(),
    architecture: 'Karpathy 4-Layer',
    layers: {
      raw: { path: 'raw/notes/', files: 10, description: '原始需求对话记录 (v1+v2)' },
      summaries: { path: 'wiki/summaries/', files: umlCount, description: 'UML建模产物 (PlantUML+SVG)' },
      baselines: { path: 'wiki/baselines/', versions: Object.keys(BASELINE_SPECS), description: '基线文档 (SRS/RTM/A2/A5)' },
      compile: { path: 'compile.js', description: '编译验证脚本' },
    },
    statistics: {
      stakeholders: 5,
      baselines: Object.keys(BASELINE_SPECS).length,
      total_ur_requirements: 53,
      p0: 27, p1: 23, p2: 3,
    },
  };
  fs.writeFileSync(
    path.join(ROOT, 'wiki', 'knowledge_index.json'),
    JSON.stringify(idx, null, 2),
    'utf-8'
  );
  console.log(`\n  Index written to: wiki/knowledge_index.json`);
}

console.log(`${'='.repeat(60)}\n`);
process.exit(allPassed ? 0 : 1);
