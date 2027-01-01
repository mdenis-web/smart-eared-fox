package com.smartearedfox.speech

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder

private const val BLOCKS_PER_SECOND = 10
private const val SHORT_RANGE = 32_768f

internal fun interface Microphone {
    /** Returns null if the microphone cannot be used now, for example during a call. */
    fun open(): Sound?
}

internal interface Sound : AutoCloseable {
    /** Waits for the next part of the sound. Returns null if another app has taken the microphone. */
    fun read(): FloatArray?
}

internal class PhoneMicrophone(context: Context) : Microphone {
    private val audio = context.getSystemService(AudioManager::class.java)

    // The app asks for the permission before it opens the microphone.
    @SuppressLint("MissingPermission")
    override fun open(): Sound? {
        val channel = AudioFormat.CHANNEL_IN_MONO
        val format = AudioFormat.ENCODING_PCM_16BIT
        // Room for a second of sound, in case the phone is busy.
        val size = maxOf(AudioRecord.getMinBufferSize(SAMPLE_RATE, channel, format), SAMPLE_RATE * Short.SIZE_BYTES)
        val record = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, SAMPLE_RATE, channel, format, size)
        if (record.state == AudioRecord.STATE_INITIALIZED) record.startRecording()
        if (record.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
            // Music stops, and notifications make no sound, so the microphone hears only the voice.
            val silence = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE).build()
            audio.requestAudioFocus(silence)
            return PhoneSound(record, onClose = { audio.abandonAudioFocusRequest(silence) })
        }
        record.release()
        return null
    }
}

private class PhoneSound(private val record: AudioRecord, private val onClose: () -> Unit) : Sound {
    private val block = ShortArray(SAMPLE_RATE / BLOCKS_PER_SECOND)

    override fun read(): FloatArray? {
        val size = record.read(block, 0, block.size)
        // During a call Android does not stop the recording but gives silence.
        val isTaken = size <= 0 || record.activeRecordingConfiguration?.isClientSilenced == true
        return if (isTaken) null else FloatArray(size) { block[it] / SHORT_RANGE }
    }

    override fun close() {
        record.stop()
        record.release()
        onClose()
    }
}
