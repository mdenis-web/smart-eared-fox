package com.smartearedfox.speech

import kotlinx.coroutines.flow.StateFlow

/** Turns speech into text on the phone. The app knows nothing about the engine behind it. */
interface SpeechRecognizer {
    /** Loads the model ahead, so that the first words appear sooner. May be skipped. */
    fun prepare()

    /** Frees the memory of the model. A recording that is not finished still gets its text. */
    fun release()

    /** Opens the microphone at once. The app must already have the permission to record. */
    fun listen(request: SpeechRequest): SpeechSession
}

/**
 * @property language ISO 639-1.
 * @property hints words that are likely to be heard, such as the names of pages.
 * @property silenceSeconds how long the user may be silent before the recording ends, or null for any time.
 */
data class SpeechRequest(
    val language: String,
    val hints: List<String> = emptyList(),
    val silenceSeconds: Int? = null,
    val maxSeconds: Int = MAX_SECONDS,
) {
    companion object {
        /** Longer recordings are not tested. */
        const val MAX_SECONDS = 600
    }
}

interface SpeechSession {
    /** Ends with [SpeechPhase.DONE]. */
    val state: StateFlow<SpeechState>

    /** Closes the microphone. What was said before is still recognized. */
    fun stop()

    /** Closes the microphone and forgets the sound. */
    fun cancel()
}

enum class SpeechPhase {
    LISTENING,

    /** The microphone is off, the last words are being recognized. */
    FINISHING,
    DONE,
}

/** Why a recording ended by itself. The text recognized before it is kept. */
enum class SpeechProblem { MICROPHONE_BUSY, NO_SPACE, NO_MODEL }

/**
 * @property ready words that will not change.
 * @property open the latest words, which may still change.
 * @property seconds how long the microphone is on.
 */
data class SpeechState(
    val phase: SpeechPhase = SpeechPhase.LISTENING,
    val ready: String = "",
    val open: String = "",
    val seconds: Int = 0,
    val problem: SpeechProblem? = null,
) {
    val text: String get() = listOf(ready, open).filter(String::isNotEmpty).joinToString(" ")
}
