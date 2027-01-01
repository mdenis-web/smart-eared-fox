package com.smartearedfox.speech

import com.smartearedfox.speech.EngineEvent.Open
import com.smartearedfox.speech.EngineEvent.Ready
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every block of the sound is one second. [FakeEngine] answers each of them with the next line of its script. */
@OptIn(ExperimentalCoroutinesApi::class)
class LiveSessionTest {
    @Test
    fun `words come one after another`() = runTest {
        val engine = FakeEngine(listOf(Open("Купить")), listOf(Ready("Купить"), Open("мол")), listOf(Open("молоко")))
        val state = session(engine, FakeMicrophone(), seconds(3)).state
        runCurrent()
        assertEquals(SpeechState(SpeechPhase.DONE, "Купить молоко.", seconds = 3), state.value)
        assertTrue(engine.isClosed)
    }

    @Test
    fun `sound said before the stop is recognized`() = runTest {
        val engine = FakeEngine(listOf(Open("раз")), listOf(Ready("раз два")))
        lateinit var session: SpeechSession
        val microphone = FakeMicrophone { if (it == 2) session.stop() }
        session = session(engine, microphone)
        runCurrent()
        assertEquals(SpeechState(SpeechPhase.DONE, "раз два молоко.", seconds = 2), session.state.value)
        assertTrue(microphone.isClosed)
    }

    @Test
    fun `silence ends the recording`() = runTest {
        val engine = FakeEngine(listOf(Open("раз")), emptyList(), listOf(Open("раз два")))
        val state = session(engine, FakeMicrophone(), SpeechRequest("ru", silenceSeconds = 2)).state
        runCurrent()
        assertEquals(SpeechPhase.DONE, state.value.phase)
        assertEquals(5, engine.pushed)
    }

    @Test
    fun `too long recording ends by itself`() = runTest {
        val state = session(FakeEngine(), FakeMicrophone(), seconds(4)).state
        runCurrent()
        assertEquals(4, state.value.seconds)
        assertEquals(null, state.value.problem)
    }

    @Test
    fun `text stays when a call takes the microphone`() = runTest {
        val state = session(FakeEngine(listOf(Ready("Купить"))), FakeMicrophone(takenAfter = 1)).state
        runCurrent()
        assertEquals(SpeechState(SpeechPhase.DONE, "Купить молоко.", "", 1, SpeechProblem.MICROPHONE_BUSY), state.value)
    }

    @Test
    fun `busy microphone and broken model are told`() = runTest {
        val busy = session(FakeEngine(), { null }).state
        val microphone = FakeMicrophone()
        val broken = session(FakeEngine(problem = SpeechProblem.NO_MODEL), microphone).state
        runCurrent()
        assertEquals(SpeechProblem.MICROPHONE_BUSY, busy.value.problem)
        assertEquals(SpeechProblem.NO_MODEL, broken.value.problem)
        assertEquals(SpeechPhase.DONE, broken.value.phase)
        assertTrue(microphone.isClosed)
    }

    @Test
    fun `nothing is recognized after the cancellation`() = runTest {
        val engine = FakeEngine()
        val session = session(engine, FakeMicrophone())
        session.cancel()
        runCurrent()
        assertEquals(0, engine.pushed)
        assertFalse(session.state.value.phase == SpeechPhase.DONE)
    }

    @Test
    fun `phone that cannot keep up is noticed, but not a late start`() {
        val late = Lag()
        assertFalse(late.isTooLong(heard = 5 * SAMPLE_RATE, recognized = SAMPLE_RATE))
        assertFalse(late.isTooLong(heard = 6 * SAMPLE_RATE, recognized = 5 * SAMPLE_RATE))
        assertTrue(late.isTooLong(heard = 9 * SAMPLE_RATE, recognized = 7 * SAMPLE_RATE))
        assertTrue(Lag().isTooLong(heard = 20 * SAMPLE_RATE, recognized = 11 * SAMPLE_RATE))
    }

    private fun seconds(max: Int) = SpeechRequest("ru", maxSeconds = max)

    private fun TestScope.session(
        engine: Engine,
        microphone: Microphone,
        request: SpeechRequest = SpeechRequest("ru"),
    ): SpeechSession {
        val thread = StandardTestDispatcher(testScheduler)
        return LiveSession(request, microphone, engine, backgroundScope, thread, thread)
    }
}

/** The last words come at the end, as with the real engine. */
private class FakeEngine(vararg script: List<EngineEvent>, private val problem: SpeechProblem? = null) :
    Engine,
    EngineSession {
    private val script = script.iterator()
    var pushed = 0
        private set
    var isClosed = false
        private set

    override fun load() {
        problem?.let { throw EngineException(it) }
    }

    override fun start(language: String, hints: List<String>) = this

    override fun saveWork() = Unit

    override fun release() = Unit

    override fun push(sound: FloatArray): List<EngineEvent> {
        pushed++
        return if (script.hasNext()) script.next() else emptyList()
    }

    override fun finish() = listOf(Ready("молоко."))

    override fun close() {
        isClosed = true
    }
}

private class FakeMicrophone(private val takenAfter: Int? = null, private val onRead: (Int) -> Unit = {}) :
    Microphone,
    Sound {
    private var seconds = 0
    var isClosed = false
        private set

    override fun open() = this

    override fun read(): FloatArray? {
        if (seconds == takenAfter) return null
        onRead(++seconds)
        return FloatArray(SAMPLE_RATE)
    }

    override fun close() {
        isClosed = true
    }
}
