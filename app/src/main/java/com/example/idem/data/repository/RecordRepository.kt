package com.example.idem.data.repository

import com.example.idem.data.local.KeyValueStore
import com.example.idem.data.local.RecordCodec
import com.example.idem.data.local.StoreKeys
import com.example.idem.data.model.TimeRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Single owner of time records. Every write updates the flow + storage. */
class RecordRepository(private val store: KeyValueStore) {

    private val _records = MutableStateFlow(
        RecordCodec.parse(store.getString(StoreKeys.RECORDS)) ?: emptyList(),
    )
    val records: StateFlow<List<TimeRecord>> = _records.asStateFlow()

    /** Replaces an existing record with the same id, or appends a new one. */
    fun upsert(record: TimeRecord) {
        val existing = _records.value.any { it.id == record.id }
        val next = if (existing) {
            _records.value.map { if (it.id == record.id) record else it }
        } else {
            _records.value + record
        }
        commit(next)
    }

    fun delete(id: String) {
        commit(_records.value.filterNot { it.id == id })
    }

    fun replaceAll(list: List<TimeRecord>) {
        commit(list)
    }

    private fun commit(list: List<TimeRecord>) {
        val sorted = list.sortedBy { it.timestamp }
        store.putString(StoreKeys.RECORDS, RecordCodec.encode(sorted))
        _records.value = sorted
    }
}
