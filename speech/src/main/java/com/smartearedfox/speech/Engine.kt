package com.smartearedfox.speech

/** The engine is not thread safe: everything here is called from one thread. */
internal interface Engine {
    /** Does nothing if the model is loaded. Throws [EngineException]. */
    fun load()

    fun start(language: String, hints: List<String>): EngineSession

    /** The phone is too slow: the next sessions must do less work, even if the text gets a bit worse. */
    fun saveWork()

    /** Frees the memory as soon as no session needs it. [load] takes it again. */
    fun release()
}

internal interface EngineSession : AutoCloseable {
    /** Takes mono sound, [SAMPLE_RATE], from -1 to 1. */
    fun push(sound: FloatArray): List<EngineEvent>

    fun finish(): List<EngineEvent>
}

internal sealed interface EngineEvent {
    /** Words to add to the text. They will not change. */
    data class Ready(val text: String) : EngineEvent

    /** The latest words, instead of the previous ones. */
    data class Open(val text: String) : EngineEvent
}

internal class EngineException(val problem: SpeechProblem, cause: Throwable? = null) : Exception(cause)

internal const val SAMPLE_RATE = 16_000
