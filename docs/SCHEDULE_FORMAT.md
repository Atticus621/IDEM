# 日程文件格式

IDEM 的日程（Week 视图）支持两种文件：

- **原生 JSON**：由 IDEM 导出，字段固定、适合程序生成；
- **ICS**：标准日历格式，适合从其他日历导出。

入口：**Settings → Schedule → Import schedule file (.ics / .json)**。导入是**追加**，不会清空已有日程；需要干净导入时先点 **Clear schedule**。

示例文件：

- [`docs/examples/schedule.json`](examples/schedule.json)
- [`docs/examples/schedule.ics`](examples/schedule.ics)
- [`docs/examples/generate_schedule.py`](examples/generate_schedule.py) — 修改事件后一键生成 JSON

---

## 一、原生 JSON

### 1. 顶层结构

推荐使用**裸数组**（App 的 “Export schedule (.json)” 导出的就是这种）：

```json
[
  { "mainName": "课程", "mainColor": "#3b82f6", "subName": "高等数学", "start": 1796601600000, "end": 1796607000000 }
]
```

也接受完整备份对象，只读取其中的 `calendarEvents`：

```json
{
  "schemaVersion": 5,
  "calendarEvents": [ ... ]
}
```

> 日程 JSON 导入只关心 `calendarEvents`，不会导入标签、记录或习惯数据。

### 2. 事件字段

| 字段 | 必填 | 类型 | 说明 |
| --- | --- | --- | --- |
| `mainName` | 建议 | string | Week 分类名，例如 `课程` / `考试` / `竞赛` / `实验` |
| `mainColor` | 建议 | string | 分类颜色，`#RRGGBB`；缺省为灰色 `#64748b` |
| `subName` | 建议 | string | **事件标题**，Week 视图显示这个；为空时显示分类名 |
| `start` | **是** | number | 开始时间，Unix **毫秒**时间戳 |
| `end` | **是** | number | 结束时间，Unix **毫秒**时间戳，必须大于 `start` |
| `location` | 否 | string | 地点，显示在事件标题下方 |
| `remind` | 否 | boolean | `true` 时在开始前 30 分钟提醒（需要通知权限） |
| `id` | 否 | string | 导入时会重新生成，不需要手动保证唯一 |
| `subColor` | 否 | string | 旧字段，已不再使用，可省略 |

非法事件（缺少 `start`/`end`、`end <= start`）会被**跳过**，其余事件仍会导入。

### 3. 完整示例

```json
[
  {
    "mainName": "课程",
    "mainColor": "#3b82f6",
    "subName": "高等数学",
    "start": 1796601600000,
    "end": 1796607000000,
    "location": "教一楼 101",
    "remind": false
  },
  {
    "mainName": "实验",
    "mainColor": "#22c55e",
    "subName": "大学物理实验",
    "start": 1796623200000,
    "end": 1796628600000,
    "location": "实验楼 102"
  }
]
```

上面时间对应：

- `1796601600000` = 2026-12-07 08:00（UTC+8）
- `1796607000000` = 2026-12-07 09:30（UTC+8）
- `1796623200000` = 2026-12-07 14:00（UTC+8）
- `1796628600000` = 2026-12-07 15:30（UTC+8）

### 4. 时间戳怎么生成

时间戳是**毫秒**，不是秒。用 Python 生成最省事（脚本使用本机时区）：

```python
from datetime import datetime

def ms(text: str) -> int:
    # "2026-12-07 08:00" -> Unix milliseconds
    return int(datetime.strptime(text, "%Y-%m-%d %H:%M").timestamp() * 1000)

print(ms("2026-12-07 08:00"))  # 1796601600000  （UTC+8）
```

也可以用命令行：

```bash
date -d '2026-12-07 08:00' +%s
# 输出秒；乘以 1000 得到毫秒
```

如果手机时区与生成脚本的时区不同，请按手机时区生成，或按 UTC 换算。

### 5. 用脚本批量生成

[`docs/examples/generate_schedule.py`](examples/generate_schedule.py) 里维护了一个 `EVENTS` 列表，改完后运行：

```bash
python3 docs/examples/generate_schedule.py my_schedule.json
```

然后把 `my_schedule.json` 导入 App 即可。

---

## 二、ICS

ICS 适合从系统日历、Outlook、Google Calendar 等导出。IDEM 支持基本的 `VEVENT`：

```ics
BEGIN:VCALENDAR
VERSION:2.0
PRODID:-//IDEM//IDEM Calendar//EN
BEGIN:VEVENT
UID:math-1@example
DTSTART:20261207T080000
DTEND:20261207T093000
SUMMARY:高等数学
CATEGORIES:课程
LOCATION:教一楼101
END:VEVENT
END:VCALENDAR
```

规则：

- `SUMMARY` → 事件标题（必填；为空的事件会跳过）。
- `CATEGORIES` → 分类名。与 Week 中已有分类同名时使用该分类颜色；未知分类使用灰色 `#94a3b8`。
- `LOCATION` → 地点。
- `DTSTART` / `DTEND`：
  - `20261207T080000`：设备本地时间；
  - `20261207T000000Z`：UTC 时间；
  - `DTSTART;VALUE=DATE:20261207`：全天事件，解析为当天 00:00。
- 没有 `DTEND` 时默认持续 1 小时。
- 目前**不解析 `VALARM`**，所以 ICS 导入的事件默认不带提醒；需要提醒请在 App 内编辑事件并打开「开始前 30 分钟提醒」。
- 文件扩展名不强制；App 通过内容是否以 `BEGIN:VCALENDAR` 开头来判断 ICS。

---

## 三、导入后的行为

- 日程会出现在 **Week** 页面对应日期。
- 导入采用**追加**模式：同一文件导入两次会产生重复事件。
- JSON 导入失败会提示 `Import failed: not valid JSON.`；ICS 中没有可识别事件会提示 `No events found in the file.`。
- 导入 `remind: true` 的 JSON 事件时，App 会同时安排本地提醒。
- 如果分类名与 Week 分类不一致，事件仍会显示，但颜色以文件里的 `mainColor` 为准。
