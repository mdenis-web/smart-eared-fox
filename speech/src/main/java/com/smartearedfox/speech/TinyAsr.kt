package com.smartearedfox.speech

import android.content.Context
import java.io.File
import java.io.IOException
import org.json.JSONArray
import org.json.JSONObject

private const val MODEL = "en-ru-uk.tzf"
private const val VOICE_DETECTOR = "silero_vad.onnx"

/** The unpacked models take 41 MB. */
private const val NEEDED_BYTES = 50_000_000L

/** TinyASR with the model from the assets of the app. */
internal class TinyAsr(private val context: Context) : Engine {
    private var models = 0L
    private var sessions = 0
    private var isReleased = false

    /** Android erases this folder when the app is updated, so a new version of the engine gets a new chance. */
    private val slowPhone = File(context.codeCacheDir, "slow-phone")

    override fun load() {
        isReleased = false
        if (models != 0L) return
        val files = unpack()
        try {
            models = NativeEngine.load(files[0].path, files[1].path)
            NativeEngine.threads(models)
        } catch (e: IllegalStateException) {
            // The next attempt unpacks them again.
            files.forEach(File::delete)
            throw EngineException(SpeechProblem.NO_MODEL, e)
        }
    }

    override fun start(language: String, hints: List<String>): EngineSession = try {
        val names = hints.joinToString().encodeToByteArray()
        val session = NativeEngine.start(models, language, slowPhone.exists(), names)
        sessions++
        TinyAsrSession(session, ::onEnd)
    } catch (e: IllegalStateException) {
        throw EngineException(SpeechProblem.NO_MODEL, e)
    }

    override fun saveWork() {
        try {
            slowPhone.createNewFile()
        } catch (_: IOException) {
            // No space. The next slow recording tries again.
        }
    }

    override fun release() {
        isReleased = true
        unloadIfFree()
    }

    private fun onEnd() {
        sessions--
        unloadIfFree()
    }

    private fun unloadIfFree() {
        if (!isReleased || sessions > 0 || models == 0L) return
        NativeEngine.unload(models)
        models = 0L
    }

    /** The engine reads only files. Android erases this folder when the app is updated, so the model is never old. */
    private fun unpack(): List<File> = try {
        listOf(MODEL, VOICE_DETECTOR).map { name ->
            File(context.codeCacheDir, name).also { if (!it.exists()) unpack(name, it) }
        }
    } catch (e: IOException) {
        val isFull = context.codeCacheDir.usableSpace < NEEDED_BYTES
        throw EngineException(if (isFull) SpeechProblem.NO_SPACE else SpeechProblem.NO_MODEL, e)
    }

    private fun unpack(name: String, file: File) {
        val part = File(file.path + ".part")
        context.assets.open(name).use { from -> part.outputStream().use(from::copyTo) }
        if (!part.renameTo(file)) throw IOException("Cannot rename $part")
    }
}

private class TinyAsrSession(private val session: Long, private val onEnd: () -> Unit) : EngineSession {
    override fun push(sound: FloatArray) = read(NativeEngine.push(session, sound, sound.size))

    override fun finish() = read(NativeEngine.finish(session))

    override fun close() {
        NativeEngine.end(session)
        onEnd()
    }
}

internal fun read(events: ByteArray?): List<EngineEvent> {
    val list = JSONArray(String(events ?: return emptyList()))
    return list.objects().mapNotNull { event ->
        when (event.getString("type")) {
            "commit" -> EngineEvent.Ready(words(event.getJSONArray("words")))
            "partial" -> EngineEvent.Open(words(event.getJSONArray("open"), event.getJSONArray("tail")))
            else -> null
        }
    }
}

private fun words(vararg lists: JSONArray): String = lists.flatMap { it.objects() }
    .fold("") { text, word ->
        // Some languages write words without spaces.
        val space = if (text.isEmpty() || word.optBoolean("join")) "" else " "
        text + space + word.getString("text")
    }

private fun JSONArray.objects(): List<JSONObject> = List(length(), ::getJSONObject)
