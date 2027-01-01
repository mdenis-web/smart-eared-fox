package com.smartearedfox.speech

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The library loads on the device, and the models inside the app fit it. */
@RunWith(AndroidJUnit4::class)
class NativeEngineTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private var models = 0L

    @Before
    fun load() {
        models = NativeEngine.load(asset("en-ru-uk.tzf").path, asset("silero_vad.onnx").path)
        assertNotEquals(0L, models)
        NativeEngine.threads(models)
    }

    @After
    fun unload() {
        if (models != 0L) NativeEngine.unload(models)
    }

    @Test
    fun silenceGivesNoWords() {
        for (lang in listOf("ru", "en")) {
            for (low in listOf(false, true)) {
                val session = NativeEngine.start(models, lang, low, "Идеи, Work 🦊".encodeToByteArray())
                val events = buildString {
                    repeat(30) { NativeEngine.push(session, FloatArray(1600), 1600)?.let { append(String(it)) } }
                    NativeEngine.finish(session)?.let { append(String(it)) }
                }
                NativeEngine.end(session)
                assertFalse("$lang, economy $low: $events", "\"text\"" in events)
            }
        }
    }

    @Test
    fun unknownLanguageIsAnError() {
        assertThrows(IllegalStateException::class.java) { NativeEngine.start(models, "xx", false, ByteArray(0)) }
    }

    @Test
    fun damagedModelIsAnError() {
        val damaged = File(context.cacheDir, "damaged.tzf").apply { writeText("not a model") }
        val vad = asset("silero_vad.onnx")
        assertThrows(IllegalStateException::class.java) { NativeEngine.load(damaged.path, vad.path) }
    }

    private fun asset(name: String) = File(context.cacheDir, name).also { file ->
        context.assets.open(name).use { from -> file.outputStream().use(from::copyTo) }
    }
}
