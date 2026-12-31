package com.smartearedfox.presentation.components

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Short messages over the bar. They stay when another tab is opened, and a new one replaces the old one. */
@Stable
class Messages(val host: SnackbarHostState, private val scope: CoroutineScope) {
    private var current: Job? = null

    fun show(text: String, action: String? = null, onAction: () -> Unit = {}) {
        current?.cancel()
        current = scope.launch {
            val duration = if (action == null) SnackbarDuration.Short else SnackbarDuration.Long
            val result = host.showSnackbar(text, action, duration = duration)
            if (result == SnackbarResult.ActionPerformed) onAction()
        }
    }
}

@Composable
fun rememberMessages(): Messages {
    val scope = rememberCoroutineScope()
    return remember { Messages(SnackbarHostState(), scope) }
}
