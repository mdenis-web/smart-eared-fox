package com.smartearedfox.presentation.pages

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.smartearedfox.R
import com.smartearedfox.presentation.markdown.MarkdownText

/** About five printed pages. Showing much more at once freezes the screen. */
internal const val SHOWN_LENGTH = 10_000

/** Shows the beginning of a very long text, and more of it when asked. */
@Composable
internal fun LongText(text: String, onCheck: (Int, Boolean) -> Unit) {
    var limit by rememberSaveable { mutableIntStateOf(SHOWN_LENGTH) }
    val shown = remember(text, limit) { text.beginning(limit) }
    Column {
        MarkdownText(shown, onCheck)
        if (shown.length < text.length) {
            TextButton(onClick = { limit += SHOWN_LENGTH }) { Text(stringResource(R.string.show_more)) }
        }
    }
}

/** At most [limit] characters, up to the end of a line if there is one. */
internal fun String.beginning(limit: Int): String {
    if (length <= limit) return this
    val lineEnd = lastIndexOf('\n', limit)
    return when {
        // Before a very long line there may be too little to stop there.
        lineEnd > limit - SHOWN_LENGTH / 2 -> take(lineEnd)

        this[limit].isLowSurrogate() -> take(limit - 1)

        else -> take(limit)
    }
}
