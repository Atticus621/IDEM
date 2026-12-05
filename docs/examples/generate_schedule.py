#!/usr/bin/env python3
"""Generate an IDEM native schedule JSON file.

Edit EVENTS below, then run:
    python3 docs/examples/generate_schedule.py my_schedule.json
"""

from __future__ import annotations

import json
import sys
from datetime import datetime


def ms(value: str) -> int:
    """Convert a local-time string like '2026-12-07 08:00' to epoch millis."""
    return int(datetime.strptime(value, "%Y-%m-%d %H:%M").timestamp() * 1000)


def event(
    title: str,
    category: str,
    color: str,
    start: str,
    end: str,
    location: str = "",
    remind: bool = False,
) -> dict:
    return {
        "mainName": category,
        "mainColor": color,
        "subName": title,
        "start": ms(start),
        "end": ms(end),
        "location": location,
        "remind": remind,
    }


# 课程 / 考试 / 竞赛 / 实验 are the built-in Week categories.
EVENTS = [
    event("高等数学", "课程", "#3b82f6", "2026-12-07 08:00", "2026-12-07 09:30", "教一楼 101"),
    event("大学物理实验", "实验", "#22c55e", "2026-12-07 14:00", "2026-12-07 15:30", "实验楼 102"),
    event("数据结构", "课程", "#3b82f6", "2026-12-08 09:00", "2026-12-08 11:00", "教学楼 C203", remind=True),
    event("程序设计竞赛", "竞赛", "#f97316", "2026-12-09 19:00", "2026-12-09 21:00", "信息楼报告厅"),
]


def main() -> None:
    output = sys.argv[1] if len(sys.argv) > 1 else "schedule.json"
    with open(output, "w", encoding="utf-8") as f:
        json.dump(EVENTS, f, ensure_ascii=False, indent=2)
        f.write("\n")
    print(f"Wrote {len(EVENTS)} events to {output}")


if __name__ == "__main__":
    main()
