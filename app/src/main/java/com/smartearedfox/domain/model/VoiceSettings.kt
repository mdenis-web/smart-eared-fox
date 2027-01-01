package com.smartearedfox.domain.model

/**
 * @property language the speech language, ISO 639-1. It does not depend on the language of the app.
 * @property isCleaning whether sounds like "um" and repeated words are removed.
 * @property silenceSeconds when a silent recording ends, or null if it only ends by a tap.
 */
data class VoiceSettings(val language: String, val isCleaning: Boolean = true, val silenceSeconds: Int? = 8)
