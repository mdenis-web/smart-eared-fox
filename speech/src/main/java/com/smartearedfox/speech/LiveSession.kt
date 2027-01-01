package com.smartearedfox.speech

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

/**
 * Reads the microphone and recognizes its sound at the same time. The sound waits in memory while the model is loading
 * or the phone is slow, so nothing is lost. Recognized sound is not kept.
 */
internal class LiveSession(
    private val request: SpeechRequest,
    private val microphone: Microphone,
    private val engine: Engine,
    scope: CoroutineScope,
    microphoneThread: CoroutineDispatcher,
    engineThread: CoroutineDispatcher,
) : SpeechSession {
    private val sound = Channel<FloatArray>(Channel.UNLIMITED)
    private val current = MutableStateFlow(SpeechState())
    private var silentSamples = 0

    @Volatile
    private var isStopped = false

    @Volatile
    private var heardSamples = 0

    override val state: StateFlow<SpeechState> = current.asStateFlow()

    private val job: Job = scope.launch {
        launch(microphoneThread) { listen() }
        launch(engineThread) { recognize() }
    }

    override fun stop() {
        isStopped = true
    }

    override fun cancel() = job.cancel()

    private suspend fun listen() {
        try {
            val isTaken = microphone.open()?.use { read(it) } ?: true
            if (isTaken) current.update { it.copy(problem = it.problem ?: SpeechProblem.MICROPHONE_BUSY) }
        } finally {
            current.update { if (it.phase == SpeechPhase.LISTENING) it.copy(phase = SpeechPhase.FINISHING) else it }
            sound.close()
        }
    }

    /** Returns true if the microphone was taken away. */
    private suspend fun read(microphone: Sound): Boolean {
        var samples = 0
        while (!isStopped && samples < request.maxSeconds * SAMPLE_RATE) {
            val block = microphone.read() ?: return true
            samples += block.size
            heardSamples = samples
            sound.trySend(block)
            current.update { it.copy(seconds = samples / SAMPLE_RATE) }
            // Ends the reading after a cancellation.
            yield()
        }
        return false
    }

    private suspend fun recognize() {
        try {
            engine.load()
            engine.start(request.language, request.hints).use { session ->
                val lag = Lag()
                var recognized = 0
                for (block in sound) {
                    // A cancelled recording must not hold up the next one.
                    currentCoroutineContext().ensureActive()
                    val before = current.value.text
                    show(session.push(block))
                    recognized += block.size
                    if (lag.isTooLong(heardSamples, recognized)) engine.saveWork()
                    stopAfterSilence(block.size, hasNewWords = current.value.text != before)
                }
                show(session.finish())
            }
        } catch (e: EngineException) {
            stop()
            current.update { it.copy(problem = e.problem) }
        }
        current.update { it.copy(phase = SpeechPhase.DONE, ready = it.text, open = "") }
    }

    /** Counts the recognized sound, not the time: on a slow phone the words appear later than they are said. */
    private fun stopAfterSilence(samples: Int, hasNewWords: Boolean) {
        silentSamples = if (hasNewWords) 0 else silentSamples + samples
        if (request.silenceSeconds != null && silentSamples >= request.silenceSeconds * SAMPLE_RATE) stop()
    }

    private fun show(events: List<EngineEvent>) = events.forEach { event ->
        current.update { state ->
            when (event) {
                is EngineEvent.Ready -> state.copy(ready = "${state.ready} ${event.text}".trim(), open = "")
                is EngineEvent.Open -> state.copy(open = event.text)
            }
        }
    }
}
