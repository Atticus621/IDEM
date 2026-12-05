package com.example.idem.data.local

/**
 * Minimal key/value persistence boundary. The production implementation is
 * SharedPreferences-backed; tests use an in-memory implementation. Keeping
 * this interface small means the storage engine (SharedPreferences → Room /
 * DataStore) can be replaced without touching repositories or UI.
 */
interface KeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun getInt(key: String, defaultValue: Int): Int
    fun putInt(key: String, value: Int)

    /** True when the key was explicitly written — even with an empty value. */
    fun contains(key: String): Boolean

    fun remove(key: String)
    fun clear()
}
