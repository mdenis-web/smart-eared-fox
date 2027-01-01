package com.smartearedfox.presentation.components

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Runs actions one after another, and to the end even if the screen is closed. */
internal class Writer(private val scope: CoroutineScope) {
    private val mutex = Mutex()

    operator fun invoke(action: suspend () -> Unit) {
        scope.launch { withContext(NonCancellable) { mutex.withLock { action() } } }
    }

    /** Waits for the actions that were started before. */
    suspend fun <T> after(action: suspend () -> T): T = mutex.withLock { action() }
}
