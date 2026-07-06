"""
============================================================================
 gen_web.py -- 生成 A1 涉众AI智能体 Web 展示界面
 农资化肥经销管理系统（选题04）

 用法: python gen_web.py
 前置: 需先运行 gen_all_agents.py 生成 A1_agent_definitions.json
 输出: wiki/baselines/BL-20260622-01/agents/A1_agents_web.html
============================================================================
"""
import json, os, sys

if sys.platform == 'win32':
    try:
        sys.stdout.reconfigure(encoding='utf-8', errors='replace')
    except Exception:
        pass

BASE = os.path.dirname(os.path.abspath(__file__))
JSON_PATH = os.path.join(BASE, 'wiki', 'baselines', 'BL-20260622-01', 'agents', 'A1_agent_definitions.json')

with open(JSON_PATH, 'r', encoding='utf-8') as f:
    data = json.load(f)

agents = data['agents']
stats = data['statistics']

# Build agent cards
cards = ''
for a in agents:
    p0 = sum(1 for r in a['reqs'] if r['pri'] == 'P0')
    p1 = sum(1 for r in a['reqs'] if r['pri'] == 'P1')
    p2 = sum(1 for r in a['reqs'] if r['pri'] == 'P2')
    ci = a['id'][-1]
    cards += f'''
    <div class="card c{ci}" onclick="openModal('{a["id"]}')">
      <div class="ch"><div class="av c{ci}">{a['avatar']}</div>
      <div><h3>{a['name']}<small>{a['role']}</small></h3><span>{a['id']}</span></div></div>
      <div class="cb">
        <div class="r"><span>需求</span><b>{len(a['reqs'])} 条</b></div>
        <div class="r"><span>优先级</span><span><em class="p0">P0 {p0}</em> <em class="p1">P1 {p1}</em> <em class="p2">P2 {p2}</em></span></div>
        <div class="r"><span>对话</span><b>v1:10轮 + v2:3段</b></div>
      </div>
    </div>'''

agents_json = json.dumps(agents, ensure_ascii=False)

html = f'''<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width,initial-scale=1.0">
<title>A1 涉众AI智能体 -- 农资化肥经销管理系统</title>
<style>
*{{margin:0;padding:0;box-sizing:border-box}}
body{{font-family:'Microsoft YaHei','PingFang SC',sans-serif;background:#f0f4f8;color:#2d3748}}
.container{{max-width:1400px;margin:0 auto;padding:20px}}
header{{background:linear-gradient(135deg,#1a365d,#2c5282);color:#fff;padding:24px;border-radius:12px;margin-bottom:18px;text-align:center}}
header h1{{font-size:24px}}header p{{opacity:.85;font-size:13px;margin-top:4px}}
header .tags{{display:flex;justify-content:center;gap:14px;margin-top:12px;flex-wrap:wrap}}
header .tags span{{background:rgba(255,255,255,.15);padding:4px 12px;border-radius:14px;font-size:11px}}
.stats{{display:flex;gap:12px;margin-bottom:18px;flex-wrap:wrap}}
.stats .s{{flex:1;min-width:110px;background:#fff;border-radius:10px;padding:16px;text-align:center;box-shadow:0 2px 6px rgba(0,0,0,.04)}}
.stats .s .n{{font-size:30px;font-weight:700;color:#2c5282}}.stats .s .l{{font-size:11px;color:#718096;margin-top:3px}}
.stats .s.p0 .n{{color:#e53e3e}}.stats .s.p1 .n{{color:#dd6b20}}
.grid{{display:grid;grid-template-columns:repeat(auto-fill,minmax(360px,1fr));gap:16px}}
.card{{background:#fff;border-radius:12px;overflow:hidden;box-shadow:0 2px 8px rgba(0,0,0,.05);cursor:pointer;transition:transform .2s;border-left:5px solid #2c5282}}
.card:hover{{transform:translateY(-3px);box-shadow:0 8px 20px rgba(0,0,0,.10)}}
.card.c1{{border-left-color:#2c5282}}.card.c2{{border-left-color:#c53030}}.card.c3{{border-left-color:#2b6cb0}}.card.c4{{border-left-color:#2f855a}}.card.c5{{border-left-color:#6b46c1}}
.ch{{display:flex;align-items:center;padding:16px;gap:12px}}
.av{{width:48px;height:48px;border-radius:50%;display:flex;align-items:center;justify-content:center;font-size:22px;font-weight:700;color:#fff;flex-shrink:0}}
.av.c1{{background:#2c5282}}.av.c2{{background:#c53030}}.av.c3{{background:#2b6cb0}}.av.c4{{background:#2f855a}}.av.c5{{background:#6b46c1}}
.ch h3{{font-size:16px}}.ch h3 small{{color:#718096;font-weight:400;font-size:12px}}.ch span{{font-size:10px;color:#a0aec0}}
.cb{{padding:0 16px 16px}}.cb .r{{display:flex;justify-content:space-between;padding:6px 0;border-bottom:1px solid #edf2f7;font-size:13px}}
.cb .r:last-child{{border:none}}
em{{display:inline-block;padding:1px 6px;border-radius:3px;font-size:10px;font-weight:700;margin:0 1px;font-style:normal}}
em.p0{{background:#fed7d7;color:#c53030}}em.p1{{background:#feebc8;color:#c05621}}em.p2{{background:#e2e8f0;color:#718096}}
.modal{{display:none;position:fixed;top:0;left:0;width:100%;height:100%;z-index:999}}
.modal.on{{display:flex;align-items:center;justify-content:center}}
.mbg{{position:absolute;top:0;left:0;width:100%;height:100%;background:rgba(0,0,0,.5)}}
.mbox{{position:relative;background:#fff;border-radius:16px;width:92%;max-width:900px;max-height:88vh;overflow-y:auto;box-shadow:0 20px 60px rgba(0,0,0,.15)}}
.mh{{position:sticky;top:0;background:#fff;padding:20px;border-bottom:1px solid #e2e8f0;display:flex;justify-content:space-between;align-items:center;z-index:1;border-radius:16px 16px 0 0}}
.mh h2{{font-size:19px}}.mclose{{background:none;border:none;font-size:24px;cursor:pointer;color:#a0aec0;padding:4px 10px;border-radius:8px}}
.mclose:hover{{background:#edf2f7;color:#2d3748}}
.mbody{{padding:20px}}.sec{{margin-bottom:18px}}.sec h3{{font-size:15px;color:#2c5282;margin-bottom:8px;padding-bottom:6px;border-bottom:2px solid #edf2f7}}
.tbl{{width:100%;border-collapse:collapse;font-size:12px}}.tbl th{{background:#edf2f7;padding:8px 10px;text-align:left;font-weight:600}}
.tbl td{{padding:8px 10px;border-bottom:1px solid #edf2f7}}.tbl tr:hover{{background:#f7fafc}}
.dl a{{display:block;padding:6px 0;color:#2c5282;text-decoration:none;font-size:13px}}.dl a:hover{{color:#6b46c1}}
footer{{text-align:center;padding:20px;color:#a0aec0;font-size:12px}}
</style></head><body>
<div class="container">
<header><h1>A1 涉众AI智能体展示平台</h1>
<p>农资化肥经销管理系统 · 选题04 · 基线 BL-20260622-01</p>
<div class="tags"><span>学号: 202321332114 | 张成长</span><span>平台: 210.34.148.101:5000</span><span>v1: JSON 50轮</span><span>v2: API 15段</span></div></header>
<div class="stats">
<div class="s"><div class="n">{stats['total_agents']}</div><div class="l">涉众AI智能体</div></div>
<div class="s"><div class="n">{stats['total_requirements']}</div><div class="l">UR需求总数</div></div>
<div class="s p0"><div class="n">{stats['p0']}</div><div class="l">P0 必实现</div></div>
<div class="s p1"><div class="n">{stats['p1']}</div><div class="l">P1 重要</div></div>
<div class="s p2"><div class="n">{stats['p2']}</div><div class="l">P2 次要</div></div>
</div>
<div class="grid">{cards}</div>
<footer>A1 涉众需求获取智能体组 · v1:50轮 + v2:15段 · {stats['total_requirements']}条UR需求 · 符合《高级软件设计实践》任务书4.2节规范</footer>
</div>

<div class="modal" id="m"><div class="mbg" onclick="closeModal()"></div><div class="mbox" id="mc"></div></div>

<script>
var AGENTS = {agents_json};
var COLORS = {{"1":"#2c5282","2":"#c53030","3":"#2b6cb0","4":"#2f855a","5":"#6b46c1"}};

function openModal(id) {{
  var a = AGENTS.find(function(x) {{ return x.id === id; }});
  if (!a) return;
  var ci = a.id.slice(-1);
  var cl = COLORS[ci];
  var h = '';
  h += '<div class="mh"><h2><span style="display:inline-block;width:38px;height:38px;border-radius:50%;background:' + cl + ';color:#fff;text-align:center;line-height:38px;margin-right:10px;font-size:18px">' + a.avatar + '</span>' + a.name + ' -- ' + a.role + '</h2><button class="mclose" onclick="closeModal()">&times;</button></div>';
  h += '<div class="mbody">';
  h += '<div class="sec"><h3>需求清单 (' + a.reqs.length + '条)</h3><table class="tbl"><thead><tr><th>需求ID</th><th>需求名称</th><th>优先级</th></tr></thead><tbody>';
  a.reqs.forEach(function(r) {{
    h += '<tr><td style="font-family:monospace;white-space:nowrap">' + r.id + '</td><td>' + r.name + '</td><td><em class="' + r.pri.toLowerCase() + '">' + r.pri + '</em></td></tr>';
  }});
  h += '</tbody></table></div>';
  h += '<div class="sec"><h3>对话记录</h3><div class="dl">';
  if (a.v1_file) h += '<a href="../../raw/notes/' + a.v1_file + '" target="_blank">v1 第一轮(原始陈述): ' + a.v1_file + '</a>';
  if (a.v2_file) h += '<a href="../../raw/notes/' + a.v2_file + '" target="_blank">v2 第二轮(第二次描述): ' + a.v2_file + '</a>';
  h += '</div></div></div>';
  document.getElementById('mc').innerHTML = h;
  document.getElementById('m').classList.add('on');
}}

function closeModal() {{ document.getElementById('m').classList.remove('on'); }}
document.addEventListener('keydown', function(e) {{ if (e.key === 'Escape') closeModal(); }});
</script>
</body></html>'''

out_path = os.path.join(BASE, 'wiki', 'baselines', 'BL-20260622-01', 'agents', 'A1_agents_web.html')
with open(out_path, 'w', encoding='utf-8') as f:
    f.write(html)
print(f"[OK] Web page generated: A1_agents_web.html")
print(f"  Agents: {len(agents)}, Total reqs: {stats['total_requirements']}")
