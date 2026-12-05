package com.example.idem.data.repository

/** Result of a validated user operation. Failure carries a UI-ready message. */
sealed interface OpResult {
    data object Success : OpResult
    data class Failure(val message: String) : OpResult
}
