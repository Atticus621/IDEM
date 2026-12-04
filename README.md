# IDEM — 24h 时间块

一款基于「24 小时时间块」理念的时间管理 Android 应用，用环形时间视图与周历直观呈现一天的时间分配。

## 功能

- **时间环 (Time Ring)**：以环形图展示一天 24 小时的时间分配
- **周历 (Week Calendar)**：按周查看每天的时间块记录
- **行为记录 (Behavior)**：标记并统计不同活动的耗时
- 本地存储，无需联网

## 技术栈

- Kotlin + Jetpack Compose (Material 3)
- Gradle (Kotlin DSL) + Version Catalog
- 本地数据持久化（应用内 `Store`）

## 截图

| 时间环 | 周历 | 行为 | 记录 |
| --- | --- | --- | --- |
| ![时间环](screenshots/01_time_ring.png) | ![周历](screenshots/02_week_calendar.png) | ![行为](screenshots/03_behavior.png) | ![记录](screenshots/04_record_added.png) |

## 构建

使用 Android Studio 打开项目，或通过命令行：

```bash
./gradlew assembleDebug
```

## 原型

`first.html` 为早期交互原型，可直接在浏览器中打开查看设计思路。
