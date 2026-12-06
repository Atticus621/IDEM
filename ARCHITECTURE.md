# 架构说明

IDEM 采用「**分层 + 单向数据流 + 纯函数领域逻辑**」的中型应用架构。目标是让每类改动都只落在一个明确的层里，避免过去那种「改周视图却碰到时间环」的连锁 bug。

## 分层

```
Compose Screen (ui/*)
        │  用户事件
        ▼
ViewModel (ui/*ViewModel)
        │  调用仓库 / 纯函数校验
        ▼
Repository (data/repository)
        │  唯一写入口；StateFlow 单一数据源
        ▼
Codec + KeyValueStore (data/local)
        │
        ▼
SharedPreferences
```

`domain/` 是不依赖 Android / Compose 的纯 Kotlin：日期区间、24h 环分段、周/月视图布局与热力值、习惯计数规则、时间输入校验、版本比较。它们都有单元测试。

```
com.example.idem
├── IdemApplication.kt        # 创建 AppContainer
├── MainActivity.kt           # 只负责 edge-to-edge + setContent
├── di/                       # 手动依赖注入（容器 + ViewModel 工厂）
├── core/                     # Clock、Dates（无 Android 依赖）
├── domain/                   # 纯业务规则（有测试）
├── data/
│   ├── model/                # 领域模型 + 版本号 + 默认数据
│   ├── local/                # KeyValueStore、各类型 JSON Codec、Schema
│   ├── repository/           # 标签 / 记录 / 日程 / 习惯 / 使用统计仓库
│   ├── service/              # 备份、日程导入导出、使用统计采集
│   └── platform/             # Android 闹钟、通知、UsageStats 桥接
├── util/                     # ICS、系统日历、通知、自更新
└── ui/
    ├── AppRoot.kt            # 顶栏 / 底栏 / 页面切换 / 全局提示
    ├── components/           # 通用控件、调色板、统一 Confirm/Notice
    ├── time/                 # 24h 环 + 记录弹窗 + 标签选择
    ├── week/                 # 周视图 / 月热力图 + 事件弹窗 + 分类管理
    ├── habits/               # Daily / Positive / Negative
    ├── usage/                # Apps：屏幕时间、24 小时分布、各应用时长
    ├── settings/             # 更新、备份、日程导入导出、锁屏快捷记录
    └── quickadd/             # 锁屏悬浮小窗（Activity + ViewModel）
```

## 数据流规则

1. **UI 不碰存储**：Compose 只读 ViewModel 的 `StateFlow` / Compose State，只调用 ViewModel 方法。
2. **仓库是唯一写入口**：所有增删改都经过 `LabelRepository` / `RecordRepository` / `ScheduleRepository` / `HabitRepository`。写操作同时更新 `StateFlow` 和磁盘，界面自动刷新。
3. **派生数据用纯函数**：
   - 某天的记录 → `RecordQueries.forDay`
   - 24h 环分段 → `RingSegments.build`
   - 周视图事件块 / 重叠 → `WeekLayout.build`
   - 月网格 / 每日已安排时长 / 热力比例 → `MonthGrid.build` / `scheduledMillis` / `heatFraction`
   - 习惯目标、额外计数、每日上限 → `HabitRules`
   - 时间输入校验 → `RecordTimeInput` / `EventTimeInput`
   - 前台会话 / 每日使用汇总 → `UsageSessions` / `UsageAggregator`
4. **ViewModel 持有界面状态**：当前日期、周、选中标签、弹窗类型等。弹窗内的文本框等临时输入留在 Compose 局部状态。
5. **跨页面提示统一走** `FeedbackState`（Notice / Confirm），每个 ViewModel 只调用 `feedback.notify/askConfirm`。

## 加/删/改功能时怎么做

以「给记录增加一个心情字段」为例：

1. `data/model/Models.kt`：给 `TimeRecord` 加字段（带默认值）。
2. `data/local/RecordCodec.kt`：读写新字段，保留旧键兼容。
3. 如果备份格式变化：`AppInfo.SCHEMA_VERSION + 1`，在 `StoreSchema`/`BackupCodec` 加迁移。
4. `RecordRepository` 的写方法保持签名或加默认参数。
5. ViewModel 加状态/动作；Screen 加 UI。
6. 在 `app/src/test` 增加：Codec 升级测试、仓库写读测试、必要的领域测试。

**不要**把业务校验写进 Composable；**不要**在 Screen 里直接 `prefs.edit()`；**不要**复制时间计算逻辑。

## 过去反复出现的 bug 与现在的防线

| 历史问题 | 现在的位置 | 回归测试 |
| --- | --- | --- |
| 周视图多小时事件被拆成多块 / 接缝 | `WeekLayout` 一次性裁剪成单块 | `WeekLayoutTest` |
| 周视图跨天、网格外、重叠计数 | `WeekLayout.eventsForDay/build` | `WeekLayoutTest` |
| 24h 环颜色跨午夜/空白区间 | `RingSegments.build` | `RingSegmentsTest` |
| 每日任务日期格式不统一（`2026-12-5` vs `2026-12-05`） | 统一 padded ISO；旧数据 `Dates.normalizeDateKey` | `DatesTest`、`RepositoryTest` |
| 主标签改名后子标签 parent 不同步 / 删主标签丢子标签 | 只在 `LabelRepository` 处理 | `LabelRepositoryTest` |
| 标签全删后重启又出现默认标签 | **键存在即视为权威**，空列表保持空 | `LabelRepositoryTest` |
| 备份导入一半失败、旧备份缺字段 | `BackupCodec` 先完整解析，再 `BackupManager` 应用 | `BackupManagerTest`、`JsonCodecTest` |
| ICS 导出再导入标题被转义字符污染 | `Schedule.icsUnescape` | `ScheduleTest` |
| 编辑事件后旧闹钟残留 | `ScheduleRepository` 每次写操作同步排程/取消 | `RepositoryTest` |

## 数据兼容

- 持久化键名见 `data/local/StoreKeys.kt`，**不要改名**；若必须改，在 `StoreSchema` 写迁移。
- 备份 JSON 键沿用历史命名（事件的 `mainName` / `subName`），Kotlin 模型已改为更清晰的 `categoryName` / `title`，由 `EventCodec` 负责映射。
- 缺失的标签集合（旧备份）回退默认值；**存在但为空**的集合保持为空。
- 新版本备份（`schemaVersion` 更高）会被拒绝，不覆盖现有数据。
- 习惯拥有独立的标签集合 `habitLabels`（schema 8），与 Time 的 main/sub
  标签互不影响；删除/重命名习惯标签时由 `HabitsViewModel` 同步更新每条习惯。
  习惯的目标次数/每日上限与完成计数也在 schema 8 加入，旧数据默认目标 1、
  无标签。
- 屏幕使用历史存于 `usageDays`（schema 7）；旧数据和旧备份缺少该键时按空历史加载。
  原始 UsageEvents 由系统保留有限时间，因此应用打开时回填最近 7 天，另有每日
  闹钟采集最近 3 天；已有某天的本地记录不会因一次更小的重读而缩小。

## 测试与构建

```bash
./gradlew testDebugUnitTest   # 纯 JVM 回归测试
./gradlew assembleDebug       # 编译 + 打包
./gradlew lintDebug           # Android lint
```

Android Studio 的 MCP 连接可用于 `build_project`、`analyze_calls`（查看真实调用关系）与运行配置。
