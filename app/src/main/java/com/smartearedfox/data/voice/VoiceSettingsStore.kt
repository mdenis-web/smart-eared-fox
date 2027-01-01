package com.smartearedfox.data.voice

import android.content.Context
import android.os.LocaleList
import androidx.core.content.edit
import com.smartearedfox.domain.model.VoiceSettings
import com.smartearedfox.domain.repository.VoiceSettingsRepository
import com.smartearedfox.parser.Languages
import com.smartearedfox.speech.SpeechRecognizer
import com.smartearedfox.speech.TinyAsrRecognizer
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val KEY_LANGUAGE = "language"
private const val KEY_CLEANING = "cleaning"
private const val KEY_SILENCE = "silence"
private const val NO_LIMIT = 0

@Singleton
class VoiceSettingsStore @Inject constructor(@ApplicationContext context: Context) : VoiceSettingsRepository {
    private val preferences = context.getSharedPreferences("voice", Context.MODE_PRIVATE)
    private val mutableSettings = MutableStateFlow(read())
    override val settings: StateFlow<VoiceSettings> = mutableSettings.asStateFlow()

    private fun read(): VoiceSettings {
        // Until the user chooses, the first language of the phone that the app understands.
        val phone = LocaleList.getDefault().run { List(size()) { get(it).language } }
        val known = phone.firstOrNull { it == Languages.supported(it) }.orEmpty()
        val default = VoiceSettings(Languages.supported(known))
        val silence = preferences.getInt(KEY_SILENCE, default.silenceSeconds ?: NO_LIMIT)
        return VoiceSettings(
            language = Languages.supported(preferences.getString(KEY_LANGUAGE, null) ?: default.language),
            isCleaning = preferences.getBoolean(KEY_CLEANING, default.isCleaning),
            silenceSeconds = silence.takeIf { it != NO_LIMIT },
        )
    }

    override fun change(settings: VoiceSettings) {
        preferences.edit {
            putString(KEY_LANGUAGE, settings.language)
            putBoolean(KEY_CLEANING, settings.isCleaning)
            putInt(KEY_SILENCE, settings.silenceSeconds ?: NO_LIMIT)
        }
        mutableSettings.value = settings
    }
}

@Module
@InstallIn(SingletonComponent::class)
interface VoiceModule {
    @Binds
    fun settings(store: VoiceSettingsStore): VoiceSettingsRepository

    companion object {
        @Provides
        @Singleton
        fun recognizer(@ApplicationContext context: Context): SpeechRecognizer = TinyAsrRecognizer(context)
    }
}
