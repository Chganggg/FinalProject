"""
零依赖的 .env 加载器。

在程序入口（src/web/app.py、src/agents/cli.py）最顶部 `import src.bootstrap`，
即可自动读取项目根目录下的 .env，把其中的键值设置进 os.environ。
已存在的环境变量不会被覆盖（os.environ.setdefault）。

这样 DEEPSEEK_API_KEY 等敏感配置只需写在 .env（.gitignore 已忽略），
不必硬编码进代码，也无需安装 python-dotenv。
"""
import os

_PROJECT_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
_ENV_PATH = os.path.join(_PROJECT_ROOT, ".env")

if os.path.exists(_ENV_PATH):
    with open(_ENV_PATH, encoding="utf-8") as _f:
        for _line in _f:
            _line = _line.strip()
            if not _line or _line.startswith("#") or "=" not in _line:
                continue
            _k, _v = _line.split("=", 1)
            _k = _k.strip()
            _v = _v.strip().strip('"').strip("'")
            if _k:
                os.environ.setdefault(_k, _v)
