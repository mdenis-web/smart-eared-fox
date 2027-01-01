package com.smartearedfox.presentation.components

import java.util.Locale

/** A language written in itself, for example "English", so that it can be found after a wrong choice. */
internal fun languageName(code: String): String {
    val locale = Locale.forLanguageTag(code)
    return locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) }
}
