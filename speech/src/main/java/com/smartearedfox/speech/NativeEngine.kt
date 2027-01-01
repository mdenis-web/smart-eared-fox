package com.smartearedfox.speech

/**
 * The functions of `fox.c`. The engine is not thread safe: call everything from one thread, and free what was created.
 * Text comes as JSON events of TinyASR in UTF-8, or null when there is nothing new.
 */
internal object NativeEngine {
    init {
        System.loadLibrary("fox")
    }

    /** Returns the loaded models. Throws [IllegalStateException] if a file is damaged. */
    external fun load(asr: String, vad: String): Long

    external fun unload(models: Long)

    /** Keeps the calling thread on the fast cores and lets the engine use them. Returns their number, 0 if unknown. */
    external fun threads(models: Long): Int

    /**
     * Starts a recognition. [low] is the economy mode, [hints] are likely words in UTF-8.
     * Throws [IllegalStateException] for an unknown language.
     */
    external fun start(models: Long, lang: String, low: Boolean, hints: ByteArray): Long

    /** Takes [n] samples of mono sound, 16 kHz, from -1 to 1. */
    external fun push(session: Long, pcm: FloatArray, n: Int): ByteArray?

    external fun finish(session: Long): ByteArray?

    external fun end(session: Long)
}
