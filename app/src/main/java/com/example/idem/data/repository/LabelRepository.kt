package com.example.idem.data.repository

import com.example.idem.data.local.KeyValueStore
import com.example.idem.data.local.LabelCodec
import com.example.idem.data.local.StoreKeys
import com.example.idem.data.model.Defaults
import com.example.idem.data.model.Label
import com.example.idem.data.model.LabelKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Single owner of the three label sets and of parent/child integrity.
 *
 * Rules enforced here (rather than in dialogs):
 *  - main / week-category names are unique case-insensitively;
 *  - sub-label names are unique within their parent;
 *  - renaming a main label rewrites its children's `parent`;
 *  - deleting a main label keeps its children as "unassigned" (no data loss);
 *  - an intentionally emptied list stays empty across restarts.
 */
class LabelRepository(private val store: KeyValueStore) {

    private val _mainLabels = MutableStateFlow(
        loadOrDefault(StoreKeys.MAIN_LABELS, Defaults.mainLabels),
    )
    private val _subLabels = MutableStateFlow(
        loadOrDefault(StoreKeys.SUB_LABELS, Defaults.subLabels),
    )
    private val _weekLabels = MutableStateFlow(
        loadOrDefault(StoreKeys.WEEK_LABELS, Defaults.weekMainLabels),
    )
    private val _habitLabels = MutableStateFlow(
        loadOrDefault(StoreKeys.HABIT_LABELS, Defaults.habitLabels),
    )

    val mainLabels: StateFlow<List<Label>> = _mainLabels.asStateFlow()
    val subLabels: StateFlow<List<Label>> = _subLabels.asStateFlow()
    val weekLabels: StateFlow<List<Label>> = _weekLabels.asStateFlow()
    val habitLabels: StateFlow<List<Label>> = _habitLabels.asStateFlow()

    fun labels(kind: LabelKind): List<Label> = when (kind) {
        LabelKind.Main -> _mainLabels.value
        LabelKind.Sub -> _subLabels.value
        LabelKind.WeekCategory -> _weekLabels.value
        LabelKind.Habit -> _habitLabels.value
    }

    /** Sub-labels that belong to [main]; empty when [main] is null. */
    fun subLabelsFor(main: Label?): List<Label> =
        if (main == null) emptyList() else _subLabels.value.filter { it.parent == main.name }

    /** Legacy sub-labels saved before parents existed (schema < 3). */
    fun unassignedSubLabels(): List<Label> = _subLabels.value.filter { it.parent.isEmpty() }

    fun add(kind: LabelKind, name: String, color: String, parent: String = ""): OpResult {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return OpResult.Failure("Name can't be empty.")

        val parentName = if (kind == LabelKind.Sub) parent.ifEmpty {
            return OpResult.Failure("Choose a main label first.")
        } else {
            ""
        }
        val siblings = when (kind) {
            LabelKind.Main, LabelKind.WeekCategory, LabelKind.Habit -> labels(kind)
            LabelKind.Sub -> _subLabels.value.filter { it.parent == parentName }
        }
        if (siblings.any { it.name.trim().equals(trimmed, ignoreCase = true) }) {
            return OpResult.Failure("That label name already exists.")
        }
        setLabels(kind, labels(kind) + Label(trimmed, color, parentName))
        return OpResult.Success
    }

    fun rename(kind: LabelKind, index: Int, newName: String): OpResult {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return OpResult.Failure("Label name can't be empty.")
        val list = labels(kind).toMutableList()
        if (index !in list.indices) return OpResult.Failure("That label no longer exists.")
        val old = list[index]
        val siblings = list.filterIndexed { i, label ->
            i != index && (kind != LabelKind.Sub || label.parent == old.parent)
        }
        if (siblings.any { it.name.trim().equals(trimmed, ignoreCase = true) }) {
            return OpResult.Failure("That label name already exists.")
        }

        list[index] = old.copy(name = trimmed)
        setLabels(kind, list)

        // Keep every child's parent pointer in sync with the renamed main.
        if (kind == LabelKind.Main && old.name != trimmed) {
            val sub = _subLabels.value.map { if (it.parent == old.name) it.copy(parent = trimmed) else it }
            persist(StoreKeys.SUB_LABELS, sub)
            _subLabels.value = sub
        }
        return OpResult.Success
    }

    fun setColor(kind: LabelKind, index: Int, color: String): OpResult {
        val list = labels(kind).toMutableList()
        if (index !in list.indices) return OpResult.Failure("That label no longer exists.")
        list[index] = list[index].copy(color = color)
        setLabels(kind, list)
        return OpResult.Success
    }

    fun delete(kind: LabelKind, index: Int): OpResult {
        val list = labels(kind).toMutableList()
        if (index !in list.indices) return OpResult.Failure("That label no longer exists.")
        val removed = list.removeAt(index)
        setLabels(kind, list)

        if (kind == LabelKind.Main) {
            // Keep children, but detach them so they show as "Unassigned".
            val sub = _subLabels.value.map { if (it.parent == removed.name) it.copy(parent = "") else it }
            persist(StoreKeys.SUB_LABELS, sub)
            _subLabels.value = sub
        }
        return OpResult.Success
    }

    /**
     * Links a legacy unassigned sub-label to [parentName] and returns the
     * updated label (or null if it no longer exists).
     */
    fun adoptUnassigned(subName: String, parentName: String): Label? {
        val sub = _subLabels.value.firstOrNull { it.name == subName && it.parent.isEmpty() }
            ?: return _subLabels.value.firstOrNull { it.name == subName && it.parent == parentName }
            ?: return null
        if (sub.parent.isNotEmpty()) return sub
        val updated = sub.copy(parent = parentName)
        val list = _subLabels.value.map { if (it.name == subName && it.parent.isEmpty()) updated else it }
        persist(StoreKeys.SUB_LABELS, list)
        _subLabels.value = list
        return updated
    }

    /** Used by backup import and "clear all data". */
    fun replaceAll(
        main: List<Label>,
        sub: List<Label>,
        week: List<Label>,
        habit: List<Label> = Defaults.habitLabels,
    ) {
        persist(StoreKeys.MAIN_LABELS, main)
        persist(StoreKeys.SUB_LABELS, sub)
        persist(StoreKeys.WEEK_LABELS, week)
        persist(StoreKeys.HABIT_LABELS, habit)
        _mainLabels.value = main
        _subLabels.value = sub
        _weekLabels.value = week
        _habitLabels.value = habit
    }

    fun resetToDefaults() =
        replaceAll(Defaults.mainLabels, Defaults.subLabels, Defaults.weekMainLabels, Defaults.habitLabels)

    // ---------- persistence ----------

    /**
     * Absent key -> defaults (and persist them, so a later intentional
     * empty list is distinguishable). Present-but-empty -> empty.
     */
    private fun loadOrDefault(key: String, fallback: List<Label>): List<Label> {
        if (!store.contains(key)) {
            persist(key, fallback)
            return fallback
        }
        return LabelCodec.parse(store.getString(key)) ?: fallback
    }

    private fun setLabels(kind: LabelKind, list: List<Label>) {
        when (kind) {
            LabelKind.Main -> {
                persist(StoreKeys.MAIN_LABELS, list)
                _mainLabels.value = list
            }
            LabelKind.Sub -> {
                persist(StoreKeys.SUB_LABELS, list)
                _subLabels.value = list
            }
            LabelKind.WeekCategory -> {
                persist(StoreKeys.WEEK_LABELS, list)
                _weekLabels.value = list
            }
            LabelKind.Habit -> {
                persist(StoreKeys.HABIT_LABELS, list)
                _habitLabels.value = list
            }
        }
    }

    private fun persist(key: String, list: List<Label>) {
        store.putString(key, LabelCodec.encode(list))
    }
}
