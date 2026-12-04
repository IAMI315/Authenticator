"""展示层共享的用户可见文本和窗口尺寸常量。"""

import tomllib

from infrastructure.paths import resource_path

APP_NAME = "验证器桌面版"
APP_VERSION: str = tomllib.loads(resource_path("pyproject.toml").read_text(encoding="utf-8"))["project"]["version"]
COMPACT_WINDOW_SIZE = "420x360"
DEFAULT_WINDOW_SIZE = "960x640"
MIN_WINDOW_WIDTH = 860
MIN_WINDOW_HEIGHT = 520
ALL_ACCOUNTS_LABEL = "全部账号"
