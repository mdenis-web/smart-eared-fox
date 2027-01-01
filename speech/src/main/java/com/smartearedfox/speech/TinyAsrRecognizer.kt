package com.smartearedfox.speech

import android.content.Context
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch

/** Keep one for the whole app: the model takes about 80 MB of memory. */
class TinyAsrRecognizer(context: Context) : SpeechRecognizer {
    private val engine: Engine = TinyAsr(context.applicationContext)
    private val microphone = PhoneMicrophone(context.applicationContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val engineThread = Executors.newSingleThreadExecutor { Thread(it, "speech") }.asCoroutineDispatcher()

    override fun prepare() {
        scope.launch(engineThread) {
            try {
                engine.load()
            } catch (_: EngineException) {
                // The recording will meet it again and tell the user.
            }
        }
    }

    override fun release() {
        scope.launch(engineThread) { engine.release() }
    }

    override fun listen(request: SpeechRequest): SpeechSession =
        LiveSession(request, microphone, engine, scope, Dispatchers.IO, engineThread)
}
