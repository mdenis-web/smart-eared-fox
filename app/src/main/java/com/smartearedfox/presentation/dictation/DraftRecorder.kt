package com.smartearedfox.presentation.dictation

import android.database.sqlite.SQLiteException
import com.smartearedfox.domain.model.VoiceDraft
import com.smartearedfox.domain.repository.VoiceDraftRepository
import com.smartearedfox.speech.SpeechPhase
import com.smartearedfox.speech.SpeechRecognizer
import com.smartearedfox.speech.SpeechRequest
import com.smartearedfox.speech.SpeechSession
import com.smartearedfox.speech.SpeechState
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.transformWhile

/** Writes the text to the draft while the user speaks. Does not depend on the screen, which may be closed first. */
@Singleton
class DraftRecorder @Inject constructor(
    private val recognizer: SpeechRecognizer,
    private val drafts: VoiceDraftRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun prepare() = recognizer.prepare()

    /** New words are added to the text that [draft] already has. */
    fun start(draft: VoiceDraft, request: SpeechRequest): Recording {
        val session = recognizer.listen(request)
        return Recording(draft, session, scope.async { record(draft, session) })
    }

    private suspend fun record(draft: VoiceDraft, session: SpeechSession): VoiceDraft {
        var saved = draft
        var last = draft
        session.state.transformWhile { state ->
            emit(state.text)
            state.phase != SpeechPhase.DONE
        }.collect { text ->
            last = draft.plus(text)
            if (last != saved) {
                try {
                    drafts.save(last)
                    saved = last
                } catch (_: SQLiteException) {
                    // No space, for example. The words are still on the screen, and the next ones try again.
                }
            }
        }
        return last
    }
}

/** @property before the draft as it was when the recording started. */
class Recording(val before: VoiceDraft, private val session: SpeechSession, private val saving: Deferred<VoiceDraft>) {
    val state: StateFlow<SpeechState> = session.state

    fun stop() = session.stop()

    /** After it nothing is written to the draft. The words that are already there stay. */
    suspend fun cancel() {
        session.cancel()
        saving.cancelAndJoin()
    }

    /** Waits for the last words and returns the saved draft. */
    suspend fun result(): VoiceDraft = saving.await()
}

private fun VoiceDraft.plus(words: String) = copy(text = text.and(words), body = body?.and(words))

internal fun String.and(words: String): String = listOf(trimEnd(), words).filter(String::isNotEmpty).joinToString(" ")
