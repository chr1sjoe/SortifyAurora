package com.sortify.aurora.engine

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class OperationGate {
    private val mutex = Mutex()

    suspend fun <T> withLock(block: suspend () -> T): T = mutex.withLock { block() }
}
