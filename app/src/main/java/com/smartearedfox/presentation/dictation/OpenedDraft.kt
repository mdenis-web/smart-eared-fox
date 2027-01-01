package com.smartearedfox.presentation.dictation

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.smartearedfox.domain.model.VoiceDraft
import com.smartearedfox.parser.ParsedNote
import com.smartearedfox.parser.Removed

/** Dictated text while the user checks it. */
class OpenedDraft(private var draft: VoiceDraft, pageId: String?, text: String, removed: Removed = Removed()) {
    var pageId by mutableStateOf(pageId)
    val title = TextFieldState(draft.title)
    val body = TextFieldState(text)

    private var cleaning by mutableStateOf(Cleaning(text, draft.text, removed))

    /** Null if nothing was removed, or if the text was changed by hand: then it must not be replaced. */
    val removed: Removed? get() = cleaning.takeIf { body.text.contentEquals(it.text) }?.removed?.takeIf { !it.isEmpty }

    fun bringBack() {
        if (removed != null) body.setTextAndPlaceCursorAtEnd(cleaning.original)
    }

    /** Puts new words after the text, whatever the user has done with it. [spoken] are the words before cleaning. */
    internal fun add(spoken: String, note: ParsedNote) {
        val before = body.text.toString()
        val last = removed
        cleaning = Cleaning(
            text = before.and(note.text),
            original = (if (last == null) before else cleaning.original).and(spoken),
            removed = (last ?: Removed()) + note.removed,
        )
        draft = draft.copy(text = draft.text.and(spoken))
        body.setTextAndPlaceCursorAtEnd(cleaning.text)
    }

    internal fun edited(): VoiceDraft =
        draft.copy(pageId = pageId, title = title.text.trim().toString(), body = body.text.toString())

    private class Cleaning(val text: String, val original: String, val removed: Removed)
}

private operator fun Removed.plus(other: Removed) =
    Removed(fillers + other.fillers, repeats + other.repeats, command ?: other.command)
