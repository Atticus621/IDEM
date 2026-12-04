package com.example.idem.data

data class Label(val name: String, val color: String)

data class TimeRecord(
    val id: String,
    val mainName: String,
    val mainColor: String,
    val subName: String,
    val subColor: String,
    val timestamp: Long,
    val displayTime: String
)

data class CalendarEvent(
    val id: String,
    val mainName: String,
    val mainColor: String,
    val subName: String,
    val subColor: String,
    val start: Long,
    val end: Long
)

data class DailyTask(val id: String, val name: String, val done: Boolean)

data class PositiveTask(
    val id: String,
    val name: String,
    val done: Boolean,
    val createTime: Long,
    val finishTime: Long?
)

data class NegativeBehavior(
    val id: String,
    val name: String,
    val records: List<Long> // record times
)

object Defaults {
    val palette = listOf(
        "#ef4444", "#f97316", "#f59e0b", "#eab308", "#84cc16", "#22c55e", "#10b981", "#14b8a6",
        "#06b6d4", "#0ea5e9", "#3b82f6", "#6366f1", "#8b5cf6", "#a855f7", "#d946ef", "#ec4899",
        "#f43f5e", "#a1a1aa", "#737373", "#525252", "#334155", "#888888"
    )

    val mainLabels = listOf(
        Label("睡觉", "#888888"),
        Label("看手机", "#f87171"),
        Label("学习", "#3b82f6"),
        Label("吃饭", "#facc15"),
        Label("运动", "#22c55e")
    )

    val subLabels = listOf(
        Label("上课", "#93c5fd"),
        Label("刷题", "#2563eb"),
        Label("休息", "#c4b5fd"),
        Label("通勤", "#fde68a")
    )
}
