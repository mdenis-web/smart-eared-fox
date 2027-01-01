package com.smartearedfox.presentation.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.smartearedfox.R
import com.smartearedfox.domain.model.VoiceSettings
import com.smartearedfox.parser.Languages
import com.smartearedfox.presentation.components.ChoiceDialog
import com.smartearedfox.presentation.components.languageName

/** Null is for a recording that only the user ends. */
private val SILENCES = listOf(5, 8, 15, 30, null)

private enum class VoiceDialog { LANGUAGE, SILENCE }

@Composable
internal fun VoiceSection(voice: VoiceSettings, onChange: (VoiceSettings) -> Unit) {
    var dialog by rememberSaveable { mutableStateOf<VoiceDialog?>(null) }
    SectionTitle(R.string.settings_voice)
    SettingRow(
        title = stringResource(R.string.settings_speech_language),
        text = languageName(voice.language),
        onClick = { dialog = VoiceDialog.LANGUAGE },
    )
    SwitchRow(stringResource(R.string.settings_cleaning), voice.isCleaning, { onChange(voice.copy(isCleaning = it)) })
    SettingRow(
        title = stringResource(R.string.settings_silence),
        text = silence(voice.silenceSeconds),
        onClick = { dialog = VoiceDialog.SILENCE },
    )
    when (dialog) {
        null -> Unit

        VoiceDialog.LANGUAGE -> SpeechLanguageDialog(
            selected = voice.language,
            onSelect = {
                dialog = null
                onChange(voice.copy(language = it))
            },
            onDismiss = { dialog = null },
        )

        VoiceDialog.SILENCE -> ChoiceDialog(
            title = stringResource(R.string.settings_silence),
            options = SILENCES.map { it to silence(it) },
            selected = voice.silenceSeconds,
            onSelect = {
                dialog = null
                onChange(voice.copy(silenceSeconds = it))
            },
            onDismiss = { dialog = null },
        )
    }
}

@Composable
internal fun SpeechLanguageDialog(selected: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) = ChoiceDialog(
    title = stringResource(R.string.settings_speech_language),
    options = Languages.all.map { it.code to languageName(it.code) },
    selected = selected,
    onSelect = onSelect,
    onDismiss = onDismiss,
)

@Composable
private fun silence(seconds: Int?): String =
    seconds?.let { pluralStringResource(R.plurals.seconds, it, it) } ?: stringResource(R.string.settings_silence_off)
