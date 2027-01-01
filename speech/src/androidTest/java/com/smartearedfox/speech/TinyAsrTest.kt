package com.smartearedfox.speech

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TinyAsrTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun wordsOfTheEngineBecomeText() {
        val json = """[
            {"type": "commit", "words": [{"text": "Купить", "start": 0.1, "end": 0.5}, {"text": "сыр,", "start": 1}]},
            {"type": "eou", "at": 3.1, "p": 0.93},
            {"type": "partial", "open": [{"text": "два"}], "tail": [{"text": "ки"}, {"text": "ло", "join": true}]}
        ]"""
        val expected = listOf(EngineEvent.Ready("Купить сыр,"), EngineEvent.Open("два кило"))
        assertEquals(expected, read(json.encodeToByteArray()))
        assertEquals(emptyList<EngineEvent>(), read(null))
    }

    @Test
    fun modelIsUnpackedAndWorks() {
        val engine = TinyAsr(context)
        engine.load()
        engine.start("ru", listOf("Идеи", "Работа")).use { session ->
            val events = List(20) { session.push(FloatArray(SAMPLE_RATE / 10)) }.flatten() + session.finish()
            assertEquals("", events.joinToString("") { (it as? EngineEvent.Ready)?.text.orEmpty() })
        }
    }

    @Test
    fun damagedModelIsReplacedNextTime() {
        val model = File(context.codeCacheDir, "en-ru-uk.tzf").apply { writeText("not a model") }
        val error = assertThrows(EngineException::class.java) { TinyAsr(context).load() }
        assertEquals(SpeechProblem.NO_MODEL, error.problem)
        TinyAsr(context).load()
        check(model.length() > 1_000_000)
    }
}
