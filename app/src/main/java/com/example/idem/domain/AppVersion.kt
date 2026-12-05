package com.example.idem.domain

/** Semantic-version comparison used by the self-updater. */
object AppVersion {
    /** Numeric comparison, e.g. 2.10.0 > 2.3.0. */
    fun isNewer(latest: String, current: String): Boolean {
        val l = latest.split('.').map { it.toIntOrNull() ?: 0 }
        val c = current.split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(l.size, c.size)) {
            val a = l.getOrElse(i) { 0 }
            val b = c.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }
}
