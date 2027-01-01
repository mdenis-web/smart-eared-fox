package com.smartearedfox.domain.repository

import com.smartearedfox.domain.model.VoiceSettings
import kotlinx.coroutines.flow.StateFlow

interface VoiceSettingsRepository {
    val settings: StateFlow<VoiceSettings>

    fun change(settings: VoiceSettings)
}
