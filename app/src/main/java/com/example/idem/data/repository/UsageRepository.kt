package com.example.idem.data.repository

import com.example.idem.data.local.KeyValueStore
import com.example.idem.data.local.StoreKeys
import com.example.idem.data.local.UsageCodec
import com.example.idem.data.model.UsageDay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Single owner of screen-time history. Every write updates the flow and
 * persists the (bounded) day list immediately.
 */
class UsageRepository(private val store: KeyValueStore) {

    private val _days = MutableStateFlow(
        UsageCodec.parse(store.getString(StoreKeys.USAGE_DAYS)) ?: emptyList(),
    )
    val days: StateFlow<List<UsageDay>> = _days.asStateFlow()

    @Synchronized
    fun day(date: String): UsageDay? = _days.value.firstOrNull { it.date == date }

    @Synchronized
    fun upsert(day: UsageDay) = upsertAll(listOf(day))

    /**
     * Inserts/replaces by date. A day whose measured values are unchanged keeps
     * its old [UsageDay.updatedAt], so repeated refreshes do not rewrite the
     * whole history to disk with no actual change.
     */
    @Synchronized
    fun upsertAll(newDays: List<UsageDay>) {
        if (newDays.isEmpty()) return
        val current = _days.value
        val byDate = LinkedHashMap<String, UsageDay>()
        current.forEach { byDate[it.date] = it }
        newDays.forEach { incoming ->
            val old = byDate[incoming.date]
            byDate[incoming.date] = when {
                old == null -> incoming
                old.sameData(incoming) -> old
                // Usage totals only grow for a given day. A smaller re-read
                // usually means the system dropped old events; never shrink
                // the locally stored history.
                incoming.totalMillis < old.totalMillis -> old
                else -> incoming
            }
        }
        commit(byDate.values.sortedBy { it.date }.takeLast(MAX_DAYS))
    }

    @Synchronized
    fun replaceAll(days: List<UsageDay>) {
        val deduped = days.associateBy { it.date }.values
            .sortedBy { it.date }
            .takeLast(MAX_DAYS)
        commit(deduped)
    }

    private fun commit(list: List<UsageDay>) {
        if (list == _days.value) return
        store.putString(StoreKeys.USAGE_DAYS, UsageCodec.encode(list))
        _days.value = list
    }

    private fun UsageDay.sameData(other: UsageDay): Boolean =
        date == other.date &&
            totalMillis == other.totalMillis &&
            hourlyMillis == other.hourlyMillis &&
            apps == other.apps

    private companion object {
        /** Two years of history keeps the backup and the JSON write bounded. */
        const val MAX_DAYS = 730
    }
}
