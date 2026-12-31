package com.smartearedfox.domain.model

/** The names are saved, so do not rename them. */
enum class AppTheme { SYSTEM, LIGHT, DARK }

/**
 * Languages of the interface. The speech language is a separate setting.
 * @property tag BCP 47, empty for the system language.
 */
enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    ENGLISH("en"),
    RUSSIAN("ru"),
}
