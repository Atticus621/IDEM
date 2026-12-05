package com.example.idem.core

/** Test seam for "now". Production code uses [SystemClock]. */
fun interface Clock {
    fun now(): Long
}

object SystemClock : Clock {
    override fun now(): Long = System.currentTimeMillis()
}
